import 'dart:io';

import 'package:aasha/features/auth/data/auth_service.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  setUp(() => SharedPreferences.setMockInitialValues({
    'auth_token': 'cached-token',
    'auth_uid': 'cached-user',
  }));

  for (final status in [401, 404]) {
    test('clears a saved session rejected with $status', () async {
      final auth = AuthService(client: MockClient((request) async {
        expect(request.headers['Authorization'], 'Bearer cached-token');
        return http.Response('{}', status);
      }));
      expect(await auth.tryAutoLogin(validateWithServer: true), isFalse);
      expect(auth.token, isNull);
      expect((await SharedPreferences.getInstance()).getString('auth_token'), isNull);
    });
  }

  test('keeps the saved session when offline', () async {
    final auth = AuthService(client: MockClient((_) async {
      throw const SocketException('Offline');
    }));
    expect(await auth.tryAutoLogin(validateWithServer: true), isTrue);
    expect(auth.token, 'cached-token');
  });

  for (final status in [200, 503]) {
    test('keeps a session for HTTP $status', () async {
      final auth = AuthService(client: MockClient((_) async => http.Response('{}', status)));
      expect(await auth.tryAutoLogin(validateWithServer: true), isTrue);
      expect(auth.token, 'cached-token');
    });
  }
}
