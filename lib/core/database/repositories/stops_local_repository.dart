import 'package:drift/drift.dart';
import 'package:uuid/uuid.dart';

import '../app_database.dart';

class StopsLocalRepository {
  final AppDatabase _database;
  final Uuid _uuid = const Uuid();

  StopsLocalRepository(this._database);

  /// Registra uma parada localmente e retorna seu UUID.
  Future<String> insertStop({
    required String tripId,
    required String locationJson,
    String? note,
    required int occurredAt,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;
    final stopId = _uuid.v4();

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

    return stopId;
  }

  /// Recupera uma parada pelo identificador.
  Future<Stop?> getStopById(String stopId) {
    return (_database.select(
      _database.stops,
    )..where((stop) => stop.id.equals(stopId))).getSingleOrNull();
  }

  /// Lista as paradas de uma viagem em ordem cronológica.
  Future<List<Stop>> getStopsByTrip(String tripId) {
    return (_database.select(_database.stops)
          ..where((stop) => stop.tripId.equals(tripId))
          ..orderBy([(stop) => OrderingTerm.asc(stop.occurredAt)]))
        .get();
  }

  /// Atualiza os dados de uma parada.
  /// A parada volta para pending para ser sincronizada futuramente.
  Future<void> updateStop({
    required String stopId,
    required String locationJson,
    String? note,
    required int occurredAt,
  }) async {
    await (_database.update(
      _database.stops,
    )..where((stop) => stop.id.equals(stopId))).write(
      StopsCompanion(
        locationJson: Value(locationJson),
        note: Value(note),
        occurredAt: Value(occurredAt),
        syncStatus: const Value('pending'),
      ),
    );
  }
}
