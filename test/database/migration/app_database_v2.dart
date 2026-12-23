import 'package:drift/drift.dart';

part 'app_database_v2.g.dart';

class SyncQueueV2 extends Table {
  TextColumn get id => text()();
  TextColumn get entityType => text()();
  TextColumn get entityId => text()();
  TextColumn get operation => text()();
  TextColumn get payloadJson => text()();

  TextColumn get status => text().withDefault(const Constant('pending'))();

  IntColumn get retryCount => integer().withDefault(const Constant(0))();

  IntColumn get maxRetries => integer().withDefault(const Constant(5))();

  IntColumn get nextAttemptAt => integer().nullable()();
  IntColumn get processingStartedAt => integer().nullable()();

  TextColumn get dependsOnOperationId => text().nullable()();
  TextColumn get lastError => text().nullable()();

  IntColumn get createdAt => integer()();
  IntColumn get updatedAt => integer()();

  @override
  String get tableName => 'sync_queue';

  @override
  Set<Column> get primaryKey => {id};
}

@DriftDatabase(tables: [SyncQueueV2])
class AppDatabaseV2 extends _$AppDatabaseV2 {
  AppDatabaseV2(super.executor);

  @override
  int get schemaVersion => 2;
}
