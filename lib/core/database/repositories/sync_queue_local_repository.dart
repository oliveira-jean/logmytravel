import 'package:drift/drift.dart';
import 'package:uuid/uuid.dart';

import '../app_database.dart';

class SyncQueueLocalRepository {
  final AppDatabase _database;
  final Uuid _uuid = const Uuid();

  SyncQueueLocalRepository(this._database);

  static const int _baseRetryDelaySeconds = 30;
  static const int _maxRetryDelaySeconds = 3600;

  // Validade inicial do lease: 5 minutos.
  static const Duration defaultLeaseDuration = Duration(minutes: 5);

  Future<String> enqueue({
    String? operationId,
    required String entityType,
    required String entityId,
    required String operation,
    required String payloadJson,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;
    final id = operationId ?? _uuid.v4();

    await _database
        .into(_database.syncQueue)
        .insert(
          SyncQueueCompanion.insert(
            id: id,
            entityType: entityType,
            entityId: entityId,
            operation: operation,
            payloadJson: payloadJson,
            createdAt: now,
            updatedAt: now,
          ),
          onConflict: DoNothing(),
        );

    return id;
  }

  // Lista operações pendentes cujo horário de retry já chegou.

  Future<List<SyncQueueData>> getPendingOperations({int limit = 50}) {
    final now = DateTime.now().millisecondsSinceEpoch;

    final syncedOperations = _database.selectOnly(_database.syncQueue)
      ..addColumns([_database.syncQueue.id])
      ..where(_database.syncQueue.status.equals('synced'));

    return (_database.select(_database.syncQueue)
          ..where(
            (item) =>
                item.status.equals('pending') &
                (item.nextAttemptAt.isNull() |
                    item.nextAttemptAt.isSmallerOrEqualValue(now)) &
                (item.dependsOnOperationId.isNull() |
                    item.dependsOnOperationId.isInQuery(syncedOperations)),
          )
          ..orderBy([(item) => OrderingTerm.asc(item.createdAt)])
          ..limit(limit))
        .get();
  }

  // Assume uma operação somente quando ela está elegível
  // e todas as suas dependências já foram sincronizadas.
  Future<String?> claimOperation(
    String operationId, {
    Duration leaseDuration = defaultLeaseDuration,
  }) async {
    if (leaseDuration <= Duration.zero) {
      throw ArgumentError.value(
        leaseDuration,
        'leaseDuration',
        'O lease precisa ter duração positiva.',
      );
    }

    final now = DateTime.now().millisecondsSinceEpoch;
    final token = _uuid.v4();
    final expiresAt = now + leaseDuration.inMilliseconds;

    return _database.transaction(() async {
      // Confere se existe uma dependência ainda não sincronizada.
      final operation = await (_database.select(
        _database.syncQueue,
      )..where((item) => item.id.equals(operationId))).getSingleOrNull();

      if (operation == null) {
        return null;
      }

      final dependencyId = operation.dependsOnOperationId;

      if (dependencyId != null) {
        final dependency = await (_database.select(
          _database.syncQueue,
        )..where((item) => item.id.equals(dependencyId))).getSingleOrNull();

        if (dependency == null || dependency.status != 'synced') {
          return null;
        }
      }

      // Aquisição atômica da operação.
      final affectedRows =
          await (_database.update(_database.syncQueue)..where(
                (item) =>
                    item.id.equals(operationId) &
                    item.status.equals('pending') &
                    (item.nextAttemptAt.isNull() |
                        item.nextAttemptAt.isSmallerOrEqualValue(now)),
              ))
              .write(
                SyncQueueCompanion(
                  status: const Value('processing'),
                  processingToken: Value(token),
                  processingStartedAt: Value(now),
                  leaseExpiresAt: Value(expiresAt),
                  updatedAt: Value(now),
                ),
              );

      return affectedRows > 0 ? token : null;
    });
  }

  // Renova a reserva enquanto o worker ainda possui um lease válido.
  Future<bool> renewLease({
    required String operationId,
    required String processingToken,
    Duration leaseDuration = defaultLeaseDuration,
  }) async {
    if (leaseDuration <= Duration.zero) {
      throw ArgumentError.value(
        leaseDuration,
        'leaseDuration',
        'O lease precisa ter duração positiva.',
      );
    }

    final now = DateTime.now().millisecondsSinceEpoch;

    final affectedRows =
        await (_database.update(_database.syncQueue)..where(
              (item) =>
                  item.id.equals(operationId) &
                  item.status.equals('processing') &
                  item.processingToken.equals(processingToken) &
                  item.leaseExpiresAt.isBiggerThanValue(now),
            ))
            .write(
              SyncQueueCompanion(
                leaseExpiresAt: Value(now + leaseDuration.inMilliseconds),
                updatedAt: Value(now),
              ),
            );

    return affectedRows > 0;
  }

  // Finaliza somente se o worker ainda possui o lease válido.
  Future<bool> markSynced({
    required String operationId,
    required String processingToken,
  }) async {
    final now = DateTime.now().millisecondsSinceEpoch;

    final affectedRows =
        await (_database.update(_database.syncQueue)..where(
              (item) =>
                  item.id.equals(operationId) &
                  item.status.equals('processing') &
                  item.processingToken.equals(processingToken) &
                  item.leaseExpiresAt.isBiggerThanValue(now),
            ))
            .write(
              SyncQueueCompanion(
                status: const Value('synced'),
                processingStartedAt: const Value(null),
                processingToken: const Value(null),
                leaseExpiresAt: const Value(null),
                nextAttemptAt: const Value(null),
                lastError: const Value(null),
                updatedAt: Value(now),
              ),
            );

    return affectedRows > 0;
  }

  // Registra falha somente para o worker que possui o lease válido.
  Future<bool> markFailed({
    required String operationId,
    required String processingToken,
    required String error,
  }) async {
    return _database.transaction(() async {
      final now = DateTime.now().millisecondsSinceEpoch;

      final current =
          await (_database.select(_database.syncQueue)..where(
                (item) =>
                    item.id.equals(operationId) &
                    item.status.equals('processing') &
                    item.processingToken.equals(processingToken) &
                    item.leaseExpiresAt.isBiggerThanValue(now),
              ))
              .getSingleOrNull();

      if (current == null) {
        return false;
      }

      final retryCount = current.retryCount + 1;
      final exhausted = retryCount >= current.maxRetries;

      final nextAttemptAt = exhausted
          ? null
          : now + (_calculateRetryDelay(retryCount) * 1000);

      final affectedRows =
          await (_database.update(_database.syncQueue)..where(
                (item) =>
                    item.id.equals(operationId) &
                    item.status.equals('processing') &
                    item.processingToken.equals(processingToken) &
                    item.leaseExpiresAt.isBiggerThanValue(now),
              ))
              .write(
                SyncQueueCompanion(
                  status: Value(exhausted ? 'dead_letter' : 'pending'),
                  retryCount: Value(retryCount),
                  nextAttemptAt: Value(nextAttemptAt),
                  processingStartedAt: const Value(null),
                  processingToken: const Value(null),
                  leaseExpiresAt: const Value(null),
                  lastError: Value(error),
                  updatedAt: Value(now),
                ),
              );

      return affectedRows > 0;
    });
  }

  int _calculateRetryDelay(int retryCount) {
    final exponent = (retryCount - 1).clamp(0, 20);
    final delay = _baseRetryDelaySeconds * (1 << exponent);

    return delay.clamp(0, _maxRetryDelaySeconds);
  }

  // Recupera exclusivamente leases expirados.
  Future<int> recoverProcessingOperations() async {
    final now = DateTime.now().millisecondsSinceEpoch;

    return (_database.update(_database.syncQueue)..where(
          (item) =>
              item.status.equals('processing') &
              item.leaseExpiresAt.isSmallerOrEqualValue(now),
        ))
        .write(
          SyncQueueCompanion(
            status: const Value('pending'),
            processingStartedAt: const Value(null),
            processingToken: const Value(null),
            leaseExpiresAt: const Value(null),
            updatedAt: Value(now),
          ),
        );
  }

  // Reprocessamento manual de operações esgotadas.
  Future<void> retryFailedOperations() async {
    final now = DateTime.now().millisecondsSinceEpoch;

    await (_database.update(_database.syncQueue)..where(
          (item) =>
              item.status.equals('dead_letter') | item.status.equals('failed'),
        ))
        .write(
          SyncQueueCompanion(
            status: const Value('pending'),
            retryCount: const Value(0),
            nextAttemptAt: const Value(null),
            processingStartedAt: const Value(null),
            processingToken: const Value(null),
            leaseExpiresAt: const Value(null),
            lastError: const Value(null),
            updatedAt: Value(now),
          ),
        );
  }
}
