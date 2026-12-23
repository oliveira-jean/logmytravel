import 'dart:io';

import 'package:drift/drift.dart' show Value;
import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:log_my_travel/core/database/app_database.dart';

import 'migration/app_database_v1.dart';
import 'migration/app_database_v2.dart';
import 'migration/app_database_v3.dart';

void main() {
  late File databaseFile;

  setUp(() {
    databaseFile = File(
      '${Directory.systemTemp.path}/logmytravel_migration_test.sqlite',
    );

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }
  });

  tearDown(() {
    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }
  });

  test('deve migrar SyncQueue V1 para V4 preservando os dados', () async {
    final oldDatabase = AppDatabaseV1(NativeDatabase(databaseFile));

    final now = DateTime.now().millisecondsSinceEpoch;

    await oldDatabase
        .into(oldDatabase.syncQueueV1)
        .insert(
          SyncQueueV1Companion.insert(
            id: 'operation-v1-001',
            entityType: 'trip',
            entityId: 'trip-001',
            operation: 'create',
            payloadJson: '{"id":"trip-001"}',
            createdAt: now,
            updatedAt: now,
          ),
        );

    await oldDatabase.close();

    final newDatabase = AppDatabase.forTesting(NativeDatabase(databaseFile));

    try {
      final operations = await newDatabase.select(newDatabase.syncQueue).get();

      expect(operations.length, 1);
      expect(operations.first.id, 'operation-v1-001');
      expect(operations.first.maxRetries, 5);
      expect(operations.first.nextAttemptAt, null);
      expect(operations.first.processingStartedAt, null);
      expect(operations.first.dependsOnOperationId, null);
      expect(operations.first.processingToken, null);
      expect(operations.first.leaseExpiresAt, null);
    } finally {
      await newDatabase.close();
    }
  });

  test('deve migrar SyncQueue V2 para V4 preservando os dados', () async {
    final oldDatabase = AppDatabaseV2(NativeDatabase(databaseFile));

    final now = DateTime.now().millisecondsSinceEpoch;

    await oldDatabase
        .into(oldDatabase.syncQueueV2)
        .insert(
          SyncQueueV2Companion.insert(
            id: 'operation-v2-001',
            entityType: 'trip',
            entityId: 'trip-002',
            operation: 'create',
            payloadJson: '{"id":"trip-002"}',
            retryCount: const Value(2),
            createdAt: now,
            updatedAt: now,
          ),
        );

    await oldDatabase.close();

    final newDatabase = AppDatabase.forTesting(NativeDatabase(databaseFile));

    try {
      final operations = await newDatabase.select(newDatabase.syncQueue).get();

      expect(operations.length, 1);

      final operation = operations.first;

      expect(operation.id, 'operation-v2-001');
      expect(operation.entityType, 'trip');
      expect(operation.entityId, 'trip-002');
      expect(operation.operation, 'create');
      expect(operation.status, 'pending');
      expect(operation.retryCount, 2);
      expect(operation.maxRetries, 5);
      expect(operation.payloadJson, '{"id":"trip-002"}');
      expect(operation.processingToken, null);
      expect(operation.leaseExpiresAt, null);
    } finally {
      await newDatabase.close();
    }
  });

  test(
    'deve migrar SyncQueue V3 para V4 preservando dados e criando índices',
    () async {
      final oldDatabase = AppDatabaseV3(NativeDatabase(databaseFile));

      final now = DateTime.now().millisecondsSinceEpoch;

      // Insere uma operação no banco histórico V3.
      await oldDatabase
          .into(oldDatabase.syncQueueV3)
          .insert(
            SyncQueueV3Companion.insert(
              id: 'operation-v3-001',
              entityType: 'trip',
              entityId: 'trip-003',
              operation: 'create',
              payloadJson: '{"id":"trip-003"}',
              retryCount: const Value(2),
              createdAt: now,
              updatedAt: now,
            ),
          );

      await oldDatabase.close();

      // Abre o mesmo arquivo com o banco atual V4.
      final newDatabase = AppDatabase.forTesting(NativeDatabase(databaseFile));

      try {
        // Verifica a preservação dos dados.
        final operations = await newDatabase
            .select(newDatabase.syncQueue)
            .get();

        expect(operations.length, 1);

        final operation = operations.first;

        expect(operation.id, 'operation-v3-001');
        expect(operation.entityType, 'trip');
        expect(operation.entityId, 'trip-003');
        expect(operation.operation, 'create');
        expect(operation.payloadJson, '{"id":"trip-003"}');
        expect(operation.status, 'pending');
        expect(operation.retryCount, 2);
        expect(operation.maxRetries, 5);

        // Consulta os índices efetivamente criados no SQLite.
        final indexes = await newDatabase
            .customSelect(
              "SELECT name FROM sqlite_master "
              "WHERE type = 'index' AND tbl_name = 'sync_queue'",
            )
            .get();

        final indexNames = indexes
            .map((row) => row.read<String>('name'))
            .toSet();

        expect(indexNames, contains('idx_sync_queue_status_next_attempt'));

        expect(indexNames, contains('idx_sync_queue_status_lease'));

        expect(indexNames, contains('idx_sync_queue_status'));
      } finally {
        await newDatabase.close();
      }
    },
  );
}
