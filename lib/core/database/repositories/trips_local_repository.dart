import 'package:drift/drift.dart';

import '../app_database.dart';

class TripsLocalRepository {
  final AppDatabase _database;

  TripsLocalRepository(this._database);

  /// Insere uma nova viagem no SQLite.
  Future<void> insertTrip({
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
  }

  /// Busca uma viagem pelo identificador.
  Future<Trip?> getTripById(String tripId) {
    return (_database.select(
      _database.trips,
    )..where((trip) => trip.id.equals(tripId))).getSingleOrNull();
  }

  /// Busca a viagem aberta de determinado contexto.
  Future<Trip?> getOpenTrip({
    required String ownerType,
    required String ownerId,
  }) {
    return (_database.select(_database.trips)
          ..where(
            (trip) =>
                trip.ownerType.equals(ownerType) &
                trip.ownerId.equals(ownerId) &
                trip.status.equals('open'),
          )
          ..limit(1))
        .getSingleOrNull();
  }

  /// Lista as viagens de determinado contexto.
  Future<List<Trip>> getTripsByContext({
    required String ownerType,
    required String ownerId,
  }) {
    return (_database.select(_database.trips)
          ..where(
            (trip) =>
                trip.ownerType.equals(ownerType) & trip.ownerId.equals(ownerId),
          )
          ..orderBy([(trip) => OrderingTerm.desc(trip.startAt)]))
        .get();
  }
}
