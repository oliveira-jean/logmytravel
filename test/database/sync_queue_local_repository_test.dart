import 'dart:io';

import 'package:drift/drift.dart' show Value;
import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:log_my_travel/core/database/app_database.dart';
import 'package:log_my_travel/core/database/repositories/sync_queue_local_repository.dart';

void main() {
  late AppDatabase database;
  late SyncQueueLocalRepository repository;
  late File databaseFile;

  setUp(() {
    databaseFile = File(
      '${Directory.systemTemp.path}/logmytravel_sync_test.sqlite',
    );

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }

    database = AppDatabase.forTesting(NativeDatabase(databaseFile));
    repository = SyncQueueLocalRepository(database);
  });

  tearDown(() async {
    await database.close();

    if (databaseFile.existsSync()) {
      databaseFile.deleteSync();
    }
  });

  Future<String> createOperation({
    String entityType = 'trip',
    String entityId = 'trip-001',
    int maxRetries = 5,
  }) async {
    final id = await repository.enqueue(
      entityType: entityType,
      entityId: entityId,
      operation: 'create',
      payloadJson: '{}',
    );

    if (maxRetries != 5) {
      await (database.update(database.syncQueue)
            ..where((item) => item.id.equals(id)))
          .write(SyncQueueCompanion(maxRetries: Value(maxRetries)));
    }

    return id;
  }

  test('deve inserir uma operação na fila', () async {
    final id = await createOperation();

    final operations = await repository.getPendingOperations();

    expect(operations.length, 1);
    expect(operations.first.id, id);
    expect(operations.first.status, 'pending');
  });

  test('não deve duplicar operação com o mesmo UUID', () async {
    const operationId = 'operation-001';

    await repository.enqueue(
      operationId: operationId,
      entityType: 'trip',
      entityId: 'trip-001',
      operation: 'create',
      payloadJson: '{}',
    );

    await repository.enqueue(
      operationId: operationId,
      entityType: 'trip',
      entityId: 'trip-001',
      operation: 'create',
      payloadJson: '{}',
    );

    final operations = await repository.getPendingOperations();

    expect(operations.length, 1);
  });

  test('deve assumir operação e gerar token exclusivo', () async {
    final id = await createOperation();

    final token = await repository.claimOperation(id);

    expect(token, isNotNull);
    expect(token!.isNotEmpty, isTrue);

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(id))).getSingle();

    expect(operation.status, 'processing');
    expect(operation.processingToken, token);
    expect(operation.processingStartedAt, isNotNull);
    expect(operation.leaseExpiresAt, isNotNull);
  });

  test('não deve permitir dois workers assumirem a mesma operação', () async {
    final id = await createOperation();

    final tokenA = await repository.claimOperation(id);
    final tokenB = await repository.claimOperation(id);

    expect(tokenA, isNotNull);
    expect(tokenB, isNull);
  });

  test(
    'não deve assumir operação cuja dependência ainda não foi sincronizada',
    () async {
      // Cria a operação principal.
      final dependencyId = await createOperation(entityId: 'trip-dependency');

      // Cria uma operação dependente.
      final dependentId = await repository.enqueue(
        entityType: 'stop',
        entityId: 'stop-001',
        operation: 'create',
        payloadJson: '{}',
      );

      // Registra a dependência diretamente no banco.
      await (database.update(database.syncQueue)
            ..where((item) => item.id.equals(dependentId)))
          .write(SyncQueueCompanion(dependsOnOperationId: Value(dependencyId)));

      // A operação dependente não deve ser assumida.
      final token = await repository.claimOperation(dependentId);

      expect(token, isNull);

      // A operação principal deve continuar elegível.
      final dependencyToken = await repository.claimOperation(dependencyId);

      expect(dependencyToken, isNotNull);
    },
  );

  test('deve finalizar operação com token válido', () async {
    final id = await createOperation();
    final token = await repository.claimOperation(id);

    expect(token, isNotNull);

    final synced = await repository.markSynced(
      operationId: id,
      processingToken: token!,
    );

    expect(synced, isTrue);

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(id))).getSingle();

    expect(operation.status, 'synced');
    expect(operation.processingToken, isNull);
    expect(operation.leaseExpiresAt, isNull);
    expect(operation.processingStartedAt, isNull);
  });

  test('deve rejeitar finalização com token incorreto', () async {
    final id = await createOperation();
    await repository.claimOperation(id);

    final synced = await repository.markSynced(
      operationId: id,
      processingToken: 'token-incorreto',
    );

    expect(synced, isFalse);
  });

  test('deve renovar lease com token válido', () async {
    final id = await createOperation();
    final token = await repository.claimOperation(
      id,
      leaseDuration: const Duration(minutes: 1),
    );

    expect(token, isNotNull);

    final renewed = await repository.renewLease(
      operationId: id,
      processingToken: token!,
      leaseDuration: const Duration(minutes: 10),
    );

    expect(renewed, isTrue);

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(id))).getSingle();

    expect(
      operation.leaseExpiresAt,
      greaterThan(operation.processingStartedAt! + 60000),
    );
  });

  test('deve registrar falha e programar nova tentativa', () async {
    final id = await createOperation();
    final token = await repository.claimOperation(id);

    expect(token, isNotNull);

    final failed = await repository.markFailed(
      operationId: id,
      processingToken: token!,
      error: 'Erro de conexão',
    );

    expect(failed, isTrue);

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(id))).getSingle();

    expect(operation.status, 'pending');
    expect(operation.retryCount, 1);
    expect(operation.lastError, 'Erro de conexão');
    expect(operation.nextAttemptAt, isNotNull);
    expect(operation.processingToken, isNull);

    final pending = await repository.getPendingOperations();

    expect(pending, isEmpty);
  });

  test('deve encaminhar operação esgotada para dead_letter', () async {
    final id = await createOperation(maxRetries: 1);
    final token = await repository.claimOperation(id);

    expect(token, isNotNull);

    final failed = await repository.markFailed(
      operationId: id,
      processingToken: token!,
      error: 'Falha definitiva',
    );

    expect(failed, isTrue);

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(id))).getSingle();

    expect(operation.status, 'dead_letter');
    expect(operation.retryCount, 1);
  });

  test('deve reprocessar operação dead_letter', () async {
    final id = await createOperation(maxRetries: 1);
    final token = await repository.claimOperation(id);

    await repository.markFailed(
      operationId: id,
      processingToken: token!,
      error: 'Falha definitiva',
    );

    await repository.retryFailedOperations();

    final operation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(id))).getSingle();

    expect(operation.status, 'pending');
    expect(operation.retryCount, 0);
    expect(operation.nextAttemptAt, isNull);
  });

  test('deve recuperar somente leases expirados', () async {
    final idExpired = await createOperation(entityId: 'trip-expired');

    final idActive = await createOperation(entityId: 'trip-active');

    final expiredToken = await repository.claimOperation(
      idExpired,
      leaseDuration: const Duration(milliseconds: 1),
    );

    final activeToken = await repository.claimOperation(
      idActive,
      leaseDuration: const Duration(minutes: 5),
    );

    expect(expiredToken, isNotNull);
    expect(activeToken, isNotNull);

    // Aguarda o primeiro lease expirar.
    await Future<void>.delayed(const Duration(milliseconds: 20));

    final recovered = await repository.recoverProcessingOperations();

    expect(recovered, 1);

    final expiredOperation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(idExpired))).getSingle();

    final activeOperation = await (database.select(
      database.syncQueue,
    )..where((item) => item.id.equals(idActive))).getSingle();

    expect(expiredOperation.status, 'pending');
    expect(expiredOperation.processingToken, isNull);

    expect(activeOperation.status, 'processing');
    expect(activeOperation.processingToken, activeToken);
  });

  test(
    'worker antigo não pode finalizar operação assumida novamente',
    () async {
      final id = await createOperation();

      final tokenA = await repository.claimOperation(
        id,
        leaseDuration: const Duration(milliseconds: 1),
      );

      expect(tokenA, isNotNull);

      await Future<void>.delayed(const Duration(milliseconds: 20));

      await repository.recoverProcessingOperations();

      final tokenB = await repository.claimOperation(id);

      expect(tokenB, isNotNull);
      expect(tokenB, isNot(tokenA));

      final oldWorkerResult = await repository.markSynced(
        operationId: id,
        processingToken: tokenA!,
      );

      expect(oldWorkerResult, isFalse);

      final newWorkerResult = await repository.markSynced(
        operationId: id,
        processingToken: tokenB!,
      );

      expect(newWorkerResult, isTrue);
    },
  );
}
