import 'dart:io';

import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import 'tables/stops_table.dart';
import 'tables/sync_queue_table.dart';
import 'tables/trips_table.dart';

part 'app_database.g.dart';

@DriftDatabase(tables: [Trips, Stops, SyncQueue])
class AppDatabase extends _$AppDatabase {
  AppDatabase() : super(_openConnection());

  AppDatabase.forTesting(super.executor);

  @override
  int get schemaVersion => 4;

  @override
  MigrationStrategy get migration => MigrationStrategy(
    onUpgrade: (m, from, to) async {
      if (from < 2) {
        await m.addColumn(syncQueue, syncQueue.maxRetries);
        await m.addColumn(syncQueue, syncQueue.nextAttemptAt);
        await m.addColumn(syncQueue, syncQueue.processingStartedAt);
        await m.addColumn(syncQueue, syncQueue.dependsOnOperationId);
      }

      if (from < 3) {
        await m.addColumn(syncQueue, syncQueue.processingToken);
        await m.addColumn(syncQueue, syncQueue.leaseExpiresAt);
      }

      if (from < 4) {
        await m.createIndex(
          Index(
            'idx_sync_queue_status_next_attempt',
            'CREATE INDEX idx_sync_queue_status_next_attempt '
                'ON sync_queue (status, next_attempt_at, created_at)',
          ),
        );

        await m.createIndex(
          Index(
            'idx_sync_queue_status_lease',
            'CREATE INDEX idx_sync_queue_status_lease '
                'ON sync_queue (status, lease_expires_at)',
          ),
        );

        await m.createIndex(
          Index(
            'idx_sync_queue_status',
            'CREATE INDEX idx_sync_queue_status ON sync_queue (status)',
          ),
        );
      }
    },
  );
}

LazyDatabase _openConnection() {
  return LazyDatabase(() async {
    final directory = await getApplicationDocumentsDirectory();

    final file = File(p.join(directory.path, 'logmytravel.sqlite'));

    return NativeDatabase.createInBackground(file);
  });
}
