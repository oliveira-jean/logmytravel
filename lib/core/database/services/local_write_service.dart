import 'dart:convert';

import 'package:drift/drift.dart';
import 'package:uuid/uuid.dart';

import '../app_database.dart';

class LocalWriteService {
  final AppDatabase _database;
  final Uuid _uuid = const Uuid();

  LocalWriteService(this._database);

  /// Cria uma viagem e sua operação de sincronização
  /// dentro da mesma transação SQLite.
  Future<String> createTrip({
    required String id,
    required String ownerType,
    required String ownerId,
    required String createdByUid,
    required int startAt,
    required int startOdometerKm,
    required String originJson,
    required String vehicleJson,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;
    final operationId = _uuid.v4();

    final payload = {
      'id': id,
      'ownerType': ownerType,
      'ownerId': ownerId,
      'createdByUid': createdByUid,
      'status': 'open',
      'startAt': startAt,
      'startOdometerKm': startOdometerKm,
      'originJson': originJson,
      'vehicleJson': vehicleJson,
      'createdAt': now,
      'updatedAt': now,
    };

    await _database.transaction(() async {
      await _database
          .into(_database.trips)
          .insert(
            TripsCompanion.insert(
              id: id,
              ownerType: ownerType,
              ownerId: ownerId,
              createdByUid: createdByUid,
              startAt: startAt,
              startOdometerKm: startOdometerKm,
              originJson: originJson,
              vehicleJson: vehicleJson,
              createdAt: now,
              updatedAt: now,
            ),
          );

      await _database
          .into(_database.syncQueue)
          .insert(
            SyncQueueCompanion.insert(
              id: operationId,
              entityType: 'trip',
              entityId: id,
              operation: 'create',
              payloadJson: jsonEncode(payload),
              createdAt: now,
              updatedAt: now,
            ),
          );
    });

    return operationId;
  }

  /// Cria uma parada e sua operação de sincronização.
  ///
  /// Se a viagem ainda não foi sincronizada, a operação da
  /// parada dependerá da operação de criação da viagem.
  Future<String> createStop({
    required String tripId,
    required String locationJson,
    String? note,
    required int occurredAt,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;
    final stopId = _uuid.v4();
    final operationId = _uuid.v4();

    final payload = {
      'id': stopId,
      'tripId': tripId,
      'locationJson': locationJson,
      'note': note,
      'occurredAt': occurredAt,
      'createdAt': now,
    };

    await _database.transaction(() async {
      final trip = await (_database.select(
        _database.trips,
      )..where((item) => item.id.equals(tripId))).getSingleOrNull();

      if (trip == null) {
        throw StateError('Viagem não encontrada: $tripId');
      }

      final tripDependency = await _findUnfinishedOperation(
        entityType: 'trip',
        entityId: tripId,
        operation: 'create',
      );

      await _database
          .into(_database.stops)
          .insert(
            StopsCompanion.insert(
              id: stopId,
              tripId: tripId,
              locationJson: locationJson,
              note: Value(note),
              occurredAt: occurredAt,
              createdAt: now,
            ),
          );

      await _database
          .into(_database.syncQueue)
          .insert(
            SyncQueueCompanion.insert(
              id: operationId,
              entityType: 'stop',
              entityId: stopId,
              operation: 'create',
              payloadJson: jsonEncode(payload),
              dependsOnOperationId: Value(tripDependency?.id),
              createdAt: now,
              updatedAt: now,
            ),
          );
    });

    return stopId;
  }

  /// Atualiza uma parada e registra a atualização na fila.
  Future<void> updateStop({
    required String stopId,
    required String locationJson,
    String? note,
    required int occurredAt,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;
    final operationId = _uuid.v4();

    await _database.transaction(() async {
      final stop = await (_database.select(
        _database.stops,
      )..where((item) => item.id.equals(stopId))).getSingleOrNull();

      if (stop == null) {
        throw StateError('Parada não encontrada: $stopId');
      }

      final dependency = await _findUnfinishedOperation(
        entityType: 'stop',
        entityId: stopId,
      );

      await (_database.update(
        _database.stops,
      )..where((item) => item.id.equals(stopId))).write(
        StopsCompanion(
          locationJson: Value(locationJson),
          note: Value(note),
          occurredAt: Value(occurredAt),
          syncStatus: const Value('pending'),
        ),
      );

      final payload = {
        'id': stopId,
        'tripId': stop.tripId,
        'locationJson': locationJson,
        'note': note,
        'occurredAt': occurredAt,
        'updatedAt': now,
      };

      await _database
          .into(_database.syncQueue)
          .insert(
            SyncQueueCompanion.insert(
              id: operationId,
              entityType: 'stop',
              entityId: stopId,
              operation: 'update',
              payloadJson: jsonEncode(payload),
              dependsOnOperationId: Value(dependency?.id),
              createdAt: now,
              updatedAt: now,
            ),
          );
    });
  }

  /// Finaliza uma viagem localmente e registra a operação
  /// de fechamento na fila de sincronização.
  ///
  /// O destino final é armazenado em endLocationJson.
  /// As paradas intermediárias permanecem na tabela Stops.
  ///
  /// A atualização da viagem e a inclusão na fila acontecem
  /// na mesma transação SQLite.
  Future<void> closeTrip({
    required String tripId,
    required int endAt,
    required int endOdometerKm,
    required String endLocationJson,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;
    final operationId = _uuid.v4();

    await _database.transaction(() async {
      // 1. Localiza a viagem.
      final trip = await (_database.select(
        _database.trips,
      )..where((item) => item.id.equals(tripId))).getSingleOrNull();

      if (trip == null) {
        throw StateError('Viagem não encontrada: $tripId');
      }

      // 2. Impede o fechamento duplicado.
      if (trip.status != 'open') {
        throw StateError('Esta viagem já foi encerrada.');
      }

      // 3. Valida os dados de encerramento.
      if (endOdometerKm < trip.startOdometerKm) {
        throw ArgumentError(
          'A quilometragem final não pode ser menor que a inicial.',
        );
      }

      if (endAt < trip.startAt) {
        throw ArgumentError(
          'A data/hora final não pode ser anterior à inicial.',
        );
      }

      // 4. Localiza a última operação pendente da viagem.
      // Isso preserva a ordem de sincronização.
      final dependency = await _findUnfinishedOperation(
        entityType: 'trip',
        entityId: tripId,
      );

      // 5. Monta o snapshot completo da viagem encerrada.
      final payload = {
        'id': trip.id,
        'ownerType': trip.ownerType,
        'ownerId': trip.ownerId,
        'createdByUid': trip.createdByUid,
        'status': 'closed',
        'startAt': trip.startAt,
        'endAt': endAt,
        'startOdometerKm': trip.startOdometerKm,
        'endOdometerKm': endOdometerKm,
        'originJson': trip.originJson,
        'endLocationJson': endLocationJson,
        'vehicleJson': trip.vehicleJson,
        'createdAt': trip.createdAt,
        'updatedAt': now,
      };

      // 6. Atualiza a viagem no banco local.
      await (_database.update(
        _database.trips,
      )..where((item) => item.id.equals(tripId))).write(
        TripsCompanion(
          status: const Value('closed'),
          endAt: Value(endAt),
          endOdometerKm: Value(endOdometerKm),
          endLocationJson: Value(endLocationJson),
          syncStatus: const Value('pending'),
          updatedAt: Value(now),
        ),
      );

      // 7. Registra o fechamento na fila de sincronização.
      await _database
          .into(_database.syncQueue)
          .insert(
            SyncQueueCompanion.insert(
              id: operationId,
              entityType: 'trip',
              entityId: tripId,
              operation: 'close',
              payloadJson: jsonEncode(payload),
              dependsOnOperationId: Value(dependency?.id),
              createdAt: now,
              updatedAt: now,
            ),
          );
    });
  }

  /// Localiza a última operação ainda não sincronizada
  /// de uma entidade, permitindo manter a ordem das operações.

  Future<SyncQueueData?> _findUnfinishedOperation({
    required String entityType,
    required String entityId,
    String? operation,
  }) {
    final query = _database.select(_database.syncQueue)
      ..where(
        (item) =>
            item.entityType.equals(entityType) &
            item.entityId.equals(entityId) &
            item.status.isNotValue('synced'),
      );

    if (operation != null) {
      query.where((item) => item.operation.equals(operation));
    }

    query
      ..orderBy([(item) => OrderingTerm.desc(item.createdAt)])
      ..limit(1);

    return query.getSingleOrNull();
  }
}
