import 'dart:convert';
import 'package:http/http.dart' as http;
import '../../../core/config/api_config.dart';
import '../models/camp.dart';
import '../../features/auth/data/auth_service.dart';

class CampRepository {
  CampRepository({http.Client? client, AuthService? auth})
    : _client = client ?? http.Client(),
      _providedAuth = auth;
  final http.Client _client;
  final AuthService? _providedAuth;
  late final AuthService _auth = _providedAuth ?? AuthService();
  final String _baseUrl = ApiConfig.matchingBaseUrl;

  Future<void> createCamp(Camp camp) async {
    await _auth.tryAutoLogin();
    final response = await _client
        .post(
          Uri.parse('$_baseUrl/api/camps'),
          headers: {'Content-Type': 'application/json', ..._auth.authHeaders},
          body: jsonEncode(camp.toMap()),
        )
        .timeout(const Duration(seconds: 15));
    _check(response);
  }

  Future<List<Camp>> getActiveCamps() async {
    final response = await _client
        .get(Uri.parse('$_baseUrl/api/camps'))
        .timeout(const Duration(seconds: 15));

    _check(response);
    if (response.statusCode == 200) {
      final List data = jsonDecode(response.body);
      return data
          .map((e) => Camp.fromMap(e['id'], e))
          .where((c) => c.active)
          .toList();
    }
    return [];
  }

  Future<List<Camp>> getAllCamps() async {
    await _auth.tryAutoLogin();
    final response = await _client
        .get(Uri.parse('$_baseUrl/api/camps/list'), headers: _auth.authHeaders)
        .timeout(const Duration(seconds: 15));

    _check(response);
    if (response.statusCode == 200) {
      final List data = jsonDecode(response.body);
      return data.map((e) => Camp.fromMap(e['id'], e)).toList();
    }
    return [];
  }

  Future<Camp?> getCampById(String id) async {
    final camps = await getAllCamps();
    try {
      return camps.firstWhere((c) => c.id == id);
    } catch (_) {
      return null;
    }
  }

  Future<void> updateCamp(Camp camp) async {
    await _auth.tryAutoLogin();
    final response = await _client
        .put(
          Uri.parse('$_baseUrl/api/camps/${camp.id}'),
          headers: {'Content-Type': 'application/json', ..._auth.authHeaders},
          body: jsonEncode(camp.toMap()),
        )
        .timeout(const Duration(seconds: 15));
    _check(response);
  }

  void _check(http.Response response) {
    if (response.statusCode >= 200 && response.statusCode < 300) return;
    if (response.statusCode == 401 || response.statusCode == 403) {
      throw StateError('Please sign in with an approved official account.');
    }
    if (response.statusCode == 400) {
      throw StateError(
        'Check the camp details. Occupancy must be between zero and capacity.',
      );
    }
    throw StateError(
      'Camp request failed (${response.statusCode}). Please retry.',
    );
  }
}
