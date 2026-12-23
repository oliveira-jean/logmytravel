import 'package:drift/drift.dart';

class SyncQueue extends Table {
  // Identificador único da operação (UUID).
  TextColumn get id => text()();

  // Entidade afetada.
  TextColumn get entityType => text()();
  TextColumn get entityId => text()();

  // create, update ou delete.
  TextColumn get operation => text()();

  // Dados necessários para executar a operação.
  TextColumn get payloadJson => text()();

  // pending, processing, synced, failed ou dead_letter.
  TextColumn get status => text().withDefault(const Constant('pending'))();

  // Controle de tentativas.
  IntColumn get retryCount => integer().withDefault(const Constant(0))();

  IntColumn get maxRetries => integer().withDefault(const Constant(5))();

  // Agendamento da próxima tentativa.
  IntColumn get nextAttemptAt => integer().nullable()();

  // Controle de processamento.
  IntColumn get processingStartedAt => integer().nullable()();

  //identifica exclusivamente o worker que assumiu a operação.
  TextColumn get processingToken => text().nullable()();

  //determina até quando essa reserva é válida
  IntColumn get leaseExpiresAt => integer().nullable()();

  // Dependência de outra operação.
  TextColumn get dependsOnOperationId => text().nullable()();

  // Diagnóstico de falhas.
  TextColumn get lastError => text().nullable()();

  // Auditoria.
  IntColumn get createdAt => integer()();
  IntColumn get updatedAt => integer()();

  @override
  Set<Column> get primaryKey => {id};
}
