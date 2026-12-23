import 'package:drift/drift.dart';

part 'app_database_v1.g.dart';

class SyncQueueV1 extends Table {
  TextColumn get id => text()();
  TextColumn get entityType => text()();
  TextColumn get entityId => text()();
  TextColumn get operation => text()();
  TextColumn get payloadJson => text()();

  TextColumn get status => text().withDefault(const Constant('pending'))();

  IntColumn get retryCount => integer().withDefault(const Constant(0))();

  TextColumn get lastError => text().nullable()();

  IntColumn get createdAt => integer()();
  IntColumn get updatedAt => integer()();

  @override
  String get tableName => 'sync_queue';

  @override
  Set<Column> get primaryKey => {id};
}

@DriftDatabase(tables: [SyncQueueV1])
class AppDatabaseV1 extends _$AppDatabaseV1 {
  AppDatabaseV1(super.executor);

  @override
  int get schemaVersion => 1;
}
