import 'package:drift/drift.dart';

class Trips extends Table {
  TextColumn get id => text()();

  // Contexto atual do aplicativo.
  TextColumn get ownerType => text()();
  TextColumn get ownerId => text()();

  TextColumn get createdByUid => text()();

  TextColumn get status => text().withDefault(const Constant('open'))();

  IntColumn get startAt => integer()();
  IntColumn get endAt => integer().nullable()();

  IntColumn get startOdometerKm => integer()();
  IntColumn get endOdometerKm => integer().nullable()();

  // Objetos JSON preservam a estrutura atual do Firestore.
  TextColumn get originJson => text()();
  TextColumn get endLocationJson => text().nullable()();
  TextColumn get vehicleJson => text()();

  TextColumn get syncStatus => text().withDefault(const Constant('pending'))();

  IntColumn get createdAt => integer()();
  IntColumn get updatedAt => integer()();

  @override
  Set<Column> get primaryKey => {id};
}
