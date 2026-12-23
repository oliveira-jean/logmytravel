import 'package:drift/drift.dart';

import 'trips_table.dart';

class Stops extends Table {
  // Identificador UUID gerado localmente.
  TextColumn get id => text()();

  // Relacionamento com a viagem.
  TextColumn get tripId => text().references(Trips, #id)();

  // Localização armazenada em JSON.
  TextColumn get locationJson => text()();

  // Observação opcional.
  TextColumn get note => text().nullable()();

  // Data/hora da parada em Unix milliseconds.
  IntColumn get occurredAt => integer()();

  // Estado de sincronização.
  TextColumn get syncStatus => text().withDefault(const Constant('pending'))();

  IntColumn get createdAt => integer()();

  @override
  Set<Column> get primaryKey => {id};
}
