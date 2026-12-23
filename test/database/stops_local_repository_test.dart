import 'dart:io';

import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:log_my_travel/core/database/app_database.dart';
import 'package:log_my_travel/core/database/repositories/stops_local_repository.dart';

void main() {
  late AppDatabase database;
  late StopsLocalRepository repository;
  late File databaseFile;

  setUp(() {
    databaseFile = File(
      '${Directory.systemTemp.path}/logmytravel_stops_test.sqlite',
    );

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }

    database = AppDatabase.forTesting(NativeDatabase(databaseFile));

    repository = StopsLocalRepository(database);
  });

  tearDown(() async {
    await database.close();

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }
  });

  Future<void> createTrip(String tripId) async {
    final now = DateTime.now().millisecondsSinceEpoch;

    await database
        .into(database.trips)
        .insert(
          TripsCompanion.insert(
            id: tripId,
            ownerType: 'personal',
            ownerId: 'user-001',
            createdByUid: 'user-001',
            startAt: now,
            startOdometerKm: 15000,
            originJson: '{"city":"Fortaleza","state":"CE"}',
            vehicleJson: '{"model":"HB20S","plate":"ABC1234"}',
            createdAt: now,
            updatedAt: now,
          ),
        );
  }

  test('deve inserir uma parada e recuperar pelo ID', () async {
    await createTrip('trip-001');

    final stopId = await repository.insertStop(
      tripId: 'trip-001',
      locationJson: '{"city":"Maracanau","state":"CE"}',
      note: 'Atendimento técnico',
      occurredAt: 1000,
    );

    final stop = await repository.getStopById(stopId);

    expect(stop != null, isTrue);
    expect(stop!.tripId, 'trip-001');
    expect(stop.note, 'Atendimento técnico');
    expect(stop.syncStatus, 'pending');
  });

  test('deve listar paradas em ordem cronológica', () async {
    await createTrip('trip-002');

    await repository.insertStop(
      tripId: 'trip-002',
      locationJson: '{"city":"A"}',
      occurredAt: 3000,
    );

    await repository.insertStop(
      tripId: 'trip-002',
      locationJson: '{"city":"B"}',
      occurredAt: 1000,
    );

    await repository.insertStop(
      tripId: 'trip-002',
      locationJson: '{"city":"C"}',
      occurredAt: 2000,
    );

    final stops = await repository.getStopsByTrip('trip-002');

    expect(stops.length, 3);
    expect(stops[0].occurredAt, 1000);
    expect(stops[1].occurredAt, 2000);
    expect(stops[2].occurredAt, 3000);
  });

  test('não deve misturar paradas de viagens diferentes', () async {
    await createTrip('trip-003');
    await createTrip('trip-004');

    await repository.insertStop(
      tripId: 'trip-003',
      locationJson: '{"city":"Fortaleza"}',
      occurredAt: 1000,
    );

    await repository.insertStop(
      tripId: 'trip-004',
      locationJson: '{"city":"Sobral"}',
      occurredAt: 2000,
    );

    final stops = await repository.getStopsByTrip('trip-003');

    expect(stops.length, 1);
    expect(stops.first.tripId, 'trip-003');
  });

  test('deve atualizar uma parada e marcar como pending', () async {
    await createTrip('trip-005');

    final stopId = await repository.insertStop(
      tripId: 'trip-005',
      locationJson: '{"city":"Fortaleza"}',
      note: 'Nota inicial',
      occurredAt: 1000,
    );

    await repository.updateStop(
      stopId: stopId,
      locationJson: '{"city":"Caucaia","state":"CE"}',
      note: 'Nota atualizada',
      occurredAt: 2000,
    );

    final stop = await repository.getStopById(stopId);

    expect(stop != null, isTrue);
    expect(stop!.locationJson, '{"city":"Caucaia","state":"CE"}');
    expect(stop.note, 'Nota atualizada');
    expect(stop.occurredAt, 2000);
    expect(stop.syncStatus, 'pending');
  });
}
