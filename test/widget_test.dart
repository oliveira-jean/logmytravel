import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:log_my_travel/app/app.dart';
import 'package:log_my_travel/app/router.dart';

void main() {
  testWidgets('Log My Travel inicia corretamente', (WidgetTester tester) async {
    // Router isolado: não utiliza Firebase nem Firestore.
    final testRouter = GoRouter(
      initialLocation: '/',
      routes: [
        GoRoute(
          path: '/',
          builder: (context, state) =>
              const Scaffold(body: Text('Log My Travel')),
        ),
      ],
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [appRouterProvider.overrideWithValue(testRouter)],
        child: const LogMyTravelApp(),
      ),
    );

    await tester.pumpAndSettle();

    // Verifica se a aplicação foi montada.
    expect(find.byType(MaterialApp), findsOneWidget);

    // Verifica o conteúdo da tela inicial de teste.
    expect(find.text('Log My Travel'), findsOneWidget);
  });
}
