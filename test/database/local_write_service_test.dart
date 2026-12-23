import 'dart:convert';
import 'dart:io';

import 'package:drift/drift.dart'
    show Value, OrderingTerm, BooleanExpressionOperators;
import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:log_my_travel/core/database/app_database.dart';
import 'package:log_my_travel/core/database/repositories/sync_queue_local_repository.dart';
import 'package:log_my_travel/core/database/services/local_write_service.dart';

void main() {
  late AppDatabase database;
  late LocalWriteService service;
  late File databaseFile;
  late SyncQueueLocalRepository syncRepository;

  setUp(() {
    databaseFile = File(
      '${Directory.systemTemp.path}/logmytravel_local_write_test.sqlite',
    );

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }

    database = AppDatabase.forTesting(NativeDatabase(databaseFile));
    service = LocalWriteService(database);
    syncRepository = SyncQueueLocalRepository(database);
  });

  tearDown(() async {
    await database.close();

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }
  });

  Future<void> insertTrip({required String id, String status = 'open'}) async {
    final now = DateTime.now().millisecondsSinceEpoch;

    await database
        .into(database.trips)
        .insert(
          TripsCompanion.insert(
            id: id,
            ownerType: 'individual',
            ownerId: 'user-001',
            createdByUid: 'user-001',
            startAt: now,
            startOdometerKm: 1000,
            originJson: '{"city":"Fortaleza"}',
            vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
            createdAt: now,
            updatedAt: now,
            status: Value(status),
          ),
        );
  }

  test('deve criar viagem e operação na fila atomicamente', () async {
    const tripId = 'trip-local-001';

    final operationId = await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
    );

    final trip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingleOrNull();

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(operationId))).getSingleOrNull();

    expect(trip, isNotNull);
    expect(operation, isNotNull);
    expect(operation!.entityType, 'trip');
    expect(operation.entityId, tripId);
    expect(operation.operation, 'create');
    expect(operation.status, 'pending');

    final payload = jsonDecode(operation.payloadJson);

    expect(payload['id'], tripId);
    expect(payload['ownerType'], 'individual');
  });

  test('deve criar parada e operação na fila', () async {
    const tripId = 'trip-local-002';

    await insertTrip(id: tripId);

    final stopId = await service.createStop(
      tripId: tripId,
      locationJson: '{"city":"Maracanaú"}',
      note: 'Visita técnica',
      occurredAt: 1760000100000,
    );

    final stop = await (database.select(
      database.stops,
    )..where((item) => item.id.equals(stopId))).getSingleOrNull();

    final operations = await (database.select(
      database.syncQueue,
    )..where((item) => item.entityId.equals(stopId))).get();

    expect(stop, isNotNull);
    expect(stop!.tripId, tripId);
    expect(stop.note, 'Visita técnica');

    expect(operations.length, 1);
    expect(operations.first.operation, 'create');
    expect(operations.first.entityType, 'stop');
  });

  test('deve registrar dependência da parada com viagem pendente', () async {
    const tripId = 'trip-local-003';

    await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
    );

    final tripOperation = await (database.select(
      database.syncQueue,
    )..where((item) => item.entityId.equals(tripId))).getSingle();

    final stopId = await service.createStop(
      tripId: tripId,
      locationJson: '{"city":"Caucaia"}',
      occurredAt: 1760000200000,
    );

    final stopOperation = await (database.select(
      database.syncQueue,
    )..where((item) => item.entityId.equals(stopId))).getSingle();

    expect(stopOperation.dependsOnOperationId, tripOperation.id);
  });

  test('não deve criar parada para viagem inexistente', () async {
    await expectLater(
      service.createStop(
        tripId: 'trip-inexistente',
        locationJson: '{"city":"Fortaleza"}',
        occurredAt: 1760000300000,
      ),
      throwsA(isA<StateError>()),
    );

    final stops = await database.select(database.stops).get();
    final operations = await database.select(database.syncQueue).get();

    expect(stops, isEmpty);
    expect(operations, isEmpty);
  });

  test('deve atualizar parada e registrar operação update', () async {
    const tripId = 'trip-local-004';

    await insertTrip(id: tripId);

    final stopId = await service.createStop(
      tripId: tripId,
      locationJson: '{"city":"Fortaleza"}',
      occurredAt: 1760000400000,
    );

    await service.updateStop(
      stopId: stopId,
      locationJson: '{"city":"Eusébio"}',
      note: 'Equipamento revisado',
      occurredAt: 1760000500000,
    );

    final stop = await (database.select(
      database.stops,
    )..where((item) => item.id.equals(stopId))).getSingle();

    final operations = await (database.select(
      database.syncQueue,
    )..where((item) => item.entityId.equals(stopId))).get();

    expect(stop.locationJson, '{"city":"Eusébio"}');
    expect(stop.note, 'Equipamento revisado');

    expect(operations.length, 2);
    expect(operations.any((item) => item.operation == 'create'), isTrue);
    expect(operations.any((item) => item.operation == 'update'), isTrue);
  });

  test('não deve liberar parada antes da sincronização da viagem', () async {
    const tripId = 'trip-dependency-001';

    await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S"}',
    );

    final stopId = await service.createStop(
      tripId: tripId,
      locationJson: '{"city":"Caucaia"}',
      occurredAt: 1760000200000,
    );

    final pending = await syncRepository.getPendingOperations();

    expect(pending.any((item) => item.entityId == stopId), isFalse);
  });

  test('deve liberar parada depois da sincronização da viagem', () async {
    const tripId = 'trip-dependency-002';

    final tripOperationId = await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S"}',
    );

    final stopId = await service.createStop(
      tripId: tripId,
      locationJson: '{"city":"Caucaia"}',
      occurredAt: 1760000200000,
    );

    final token = await syncRepository.claimOperation(tripOperationId);

    expect(token, isNotNull);

    final synced = await syncRepository.markSynced(
      operationId: tripOperationId,
      processingToken: token!,
    );

    expect(synced, isTrue);

    final pending = await syncRepository.getPendingOperations();

    expect(pending.any((item) => item.entityId == stopId), isTrue);
  });

  test(
    'não deve liberar parada quando criação da viagem falhar definitivamente',
    () async {
      const tripId = 'trip-dead-letter-001';

      final tripOperationId = await service.createTrip(
        id: tripId,
        ownerType: 'individual',
        ownerId: 'user-001',
        createdByUid: 'user-001',
        startAt: 1760000000000,
        startOdometerKm: 1000,
        originJson: '{"city":"Fortaleza"}',
        vehicleJson: '{"model":"HB20S"}',
      );

      final stopId = await service.createStop(
        tripId: tripId,
        locationJson: '{"city":"Caucaia"}',
        occurredAt: 1760000200000,
      );

      // Simula esgotamento das tentativas da viagem.
      await (database.update(database.syncQueue)
            ..where((item) => item.id.equals(tripOperationId)))
          .write(SyncQueueCompanion(maxRetries: const Value(1)));

      final token = await syncRepository.claimOperation(tripOperationId);

      expect(token, isNotNull);

      final failed = await syncRepository.markFailed(
        operationId: tripOperationId,
        processingToken: token!,
        error: 'Falha definitiva',
      );

      expect(failed, isTrue);

      final tripOperation = await (database.select(
        database.syncQueue,
      )..where((item) => item.id.equals(tripOperationId))).getSingle();

      expect(tripOperation.status, 'dead_letter');

      final pending = await syncRepository.getPendingOperations();

      expect(pending.any((item) => item.entityId == stopId), isFalse);
    },
  );

  test('deve preservar a ordem de atualizações sucessivas da parada', () async {
    const tripId = 'trip-update-chain-001';

    await insertTrip(id: tripId);

    final stopId = await service.createStop(
      tripId: tripId,
      locationJson: '{"city":"Fortaleza"}',
      occurredAt: 1760000400000,
    );

    await service.updateStop(
      stopId: stopId,
      locationJson: '{"city":"Eusébio"}',
      note: 'Primeira atualização',
      occurredAt: 1760000500000,
    );

    await service.updateStop(
      stopId: stopId,
      locationJson: '{"city":"Aquiraz"}',
      note: 'Segunda atualização',
      occurredAt: 1760000600000,
    );

    final operations =
        await (database.select(database.syncQueue)
              ..where((item) => item.entityId.equals(stopId))
              ..orderBy([(item) => OrderingTerm.asc(item.createdAt)]))
            .get();

    expect(operations.length, 3);

    expect(operations[0].operation, 'create');
    expect(operations[1].operation, 'update');
    expect(operations[2].operation, 'update');

    expect(operations[1].dependsOnOperationId, operations[0].id);
    expect(operations[2].dependsOnOperationId, operations[1].id);

    final pending = await syncRepository.getPendingOperations();

    expect(pending.where((item) => item.entityId == stopId).length, 1);

    expect(pending.first.id, operations[0].id);
  });

  test('deve fechar viagem e registrar operação na fila', () async {
    const tripId = 'trip-close-001';

    await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
    );

    await service.closeTrip(
      tripId: tripId,
      endAt: 1760003600000,
      endOdometerKm: 1050,
      endLocationJson: '{"city":"Maracanaú"}',
    );

    final trip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingle();

    final operations =
        await (database.select(database.syncQueue)..where(
              (item) =>
                  item.entityId.equals(tripId) & item.operation.equals('close'),
            ))
            .get();

    expect(trip.status, 'closed');
    expect(trip.endAt, 1760003600000);
    expect(trip.endOdometerKm, 1050);
    expect(trip.endLocationJson, '{"city":"Maracanaú"}');
    expect(trip.syncStatus, 'pending');

    expect(operations.length, 1);

    final payload = jsonDecode(operations.first.payloadJson);

    expect(payload['status'], 'closed');
    expect(payload['endOdometerKm'], 1050);
    expect(payload['endLocationJson'], '{"city":"Maracanaú"}');
  });

  test('fechamento deve depender da criação pendente da viagem', () async {
    const tripId = 'trip-close-002';

    final createOperationId = await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S"}',
    );

    await service.closeTrip(
      tripId: tripId,
      endAt: 1760003600000,
      endOdometerKm: 1050,
      endLocationJson: '{"city":"Caucaia"}',
    );

    final closeOperation =
        await (database.select(database.syncQueue)..where(
              (item) =>
                  item.entityId.equals(tripId) & item.operation.equals('close'),
            ))
            .getSingle();

    expect(closeOperation.dependsOnOperationId, createOperationId);
  });

  test('fechamento não deve depender de criação já sincronizada', () async {
    const tripId = 'trip-close-003';

    final createOperationId = await service.createTrip(
      id: tripId,
      ownerType: 'individual',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: 1760000000000,
      startOdometerKm: 1000,
      originJson: '{"city":"Fortaleza"}',
      vehicleJson: '{"model":"HB20S"}',
    );

    final token = await syncRepository.claimOperation(createOperationId);

    expect(token, isNotNull);

    final synced = await syncRepository.markSynced(
      operationId: createOperationId,
      processingToken: token!,
    );

    expect(synced, isTrue);

    await service.closeTrip(
      tripId: tripId,
      endAt: 1760003600000,
      endOdometerKm: 1050,
      endLocationJson: '{"city":"Eusébio"}',
    );

    final closeOperation =
        await (database.select(database.syncQueue)..where(
              (item) =>
                  item.entityId.equals(tripId) & item.operation.equals('close'),
            ))
            .getSingle();

    expect(closeOperation.dependsOnOperationId, isNull);
  });

  test('não deve fechar viagem inexistente', () async {
    await expectLater(
      service.closeTrip(
        tripId: 'trip-inexistente',
        endAt: 1760003600000,
        endOdometerKm: 1050,
        endLocationJson: '{"city":"Fortaleza"}',
      ),
      throwsA(isA<StateError>()),
    );

    final operations = await database.select(database.syncQueue).get();

    expect(operations, isEmpty);
  });

  test('não deve permitir fechamento duplicado', () async {
    const tripId = 'trip-close-004';

    await insertTrip(id: tripId);

    final trip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingle();

    final endAt = trip.startAt + 3600000;

    await service.closeTrip(
      tripId: tripId,
      endAt: endAt,
      endOdometerKm: 1050,
      endLocationJson: '{"city":"Fortaleza"}',
    );

    await expectLater(
      service.closeTrip(
        tripId: tripId,
        endAt: endAt + 1000,
        endOdometerKm: 1060,
        endLocationJson: '{"city":"Caucaia"}',
      ),
      throwsA(isA<StateError>()),
    );

    final operations =
        await (database.select(database.syncQueue)..where(
              (item) =>
                  item.entityId.equals(tripId) & item.operation.equals('close'),
            ))
            .get();

    expect(operations.length, 1);
  });

  test('não deve aceitar quilometragem final inferior à inicial', () async {
    const tripId = 'trip-close-005';

    await insertTrip(id: tripId);

    final trip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingle();

    await expectLater(
      service.closeTrip(
        tripId: tripId,
        endAt: trip.startAt + 3600000,
        endOdometerKm: trip.startOdometerKm - 1,
        endLocationJson: '{"city":"Fortaleza"}',
      ),
      throwsArgumentError,
    );

    final updatedTrip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingle();

    expect(updatedTrip.status, 'open');

    final operations = await database.select(database.syncQueue).get();

    expect(operations, isEmpty);
  });

  test('não deve aceitar horário final anterior ao inicial', () async {
    const tripId = 'trip-close-006';

    await insertTrip(id: tripId);

    final trip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingle();

    await expectLater(
      service.closeTrip(
        tripId: tripId,
        endAt: trip.startAt - 1,
        endOdometerKm: 1050,
        endLocationJson: '{"city":"Fortaleza"}',
      ),
      throwsArgumentError,
    );

    final updatedTrip = await (database.select(
      database.trips,
    )..where((item) => item.id.equals(tripId))).getSingle();

    expect(updatedTrip.status, 'open');

    final operations = await database.select(database.syncQueue).get();

    expect(operations, isEmpty);
  });
}
