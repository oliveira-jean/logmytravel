import 'dart:io';

import 'package:drift/drift.dart' hide isNull, isNotNull;
import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:log_my_travel/core/database/app_database.dart';
import 'package:log_my_travel/core/database/repositories/trips_local_repository.dart';

void main() {
  late AppDatabase database;
  late TripsLocalRepository repository;
  late File databaseFile;

  setUp(() {
    databaseFile = File('${Directory.systemTemp.path}/logmytravel_test.sqlite');

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }

    database = AppDatabase.forTesting(NativeDatabase(databaseFile));

    repository = TripsLocalRepository(database);
  });

  tearDown(() async {
    await database.close();

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }
  });

  Future<void> createTrip({
    required String id,
    required String ownerType,
    required String ownerId,
    String status = 'open',
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;

    await database
        .into(database.trips)
        .insert(
          TripsCompanion.insert(
            id: id,
            ownerType: ownerType,
            ownerId: ownerId,
            createdByUid: 'user-test-001',
            startAt: now,
            startOdometerKm: 15000,
            originJson: '{"city":"Fortaleza","state":"CE"}',
            vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
            status: Value(status),
            createdAt: now,
            updatedAt: now,
          ),
        );
  }

  test('deve inserir e recuperar uma viagem pelo ID', () async {
    final now = DateTime.now().millisecondsSinceEpoch;

    await repository.insertTrip(
      id: 'trip-001',
      ownerType: 'personal',
      ownerId: 'user-001',
      createdByUid: 'user-001',
      startAt: now,
      startOdometerKm: 15000,
      originJson: '{"city":"Fortaleza","state":"CE"}',
      vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
    );

    final trip = await repository.getTripById('trip-001');

    expect(trip, isNotNull);
    expect(trip!.id, 'trip-001');
    expect(trip.ownerType, 'personal');
    expect(trip.startOdometerKm, 15000);
  });

  test('deve localizar uma viagem aberta', () async {
    await createTrip(
      id: 'trip-002',
      ownerType: 'personal',
      ownerId: 'user-001',
    );

    final trip = await repository.getOpenTrip(
      ownerType: 'personal',
      ownerId: 'user-001',
    );

    expect(trip, isNotNull);
    expect(trip!.id, 'trip-002');
    expect(trip.status, 'open');
  });

  test('não deve retornar viagem de outro contexto', () async {
    await createTrip(
      id: 'trip-003',
      ownerType: 'company',
      ownerId: 'company-001',
    );

    final trip = await repository.getOpenTrip(
      ownerType: 'personal',
      ownerId: 'user-001',
    );

    expect(trip, isNull);
  });

  test('deve listar somente viagens do contexto solicitado', () async {
    await createTrip(
      id: 'trip-004',
      ownerType: 'personal',
      ownerId: 'user-001',
    );

    await createTrip(
      id: 'trip-005',
      ownerType: 'personal',
      ownerId: 'user-001',
    );

    await createTrip(
      id: 'trip-006',
      ownerType: 'company',
      ownerId: 'company-001',
    );

    final trips = await repository.getTripsByContext(
      ownerType: 'personal',
      ownerId: 'user-001',
    );

    expect(trips.length, 2);
    expect(trips.every((trip) => trip.ownerType == 'personal'), isTrue);
  });
}
