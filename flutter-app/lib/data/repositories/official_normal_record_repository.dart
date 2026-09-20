import 'dart:convert';
import '../../features/auth/data/auth_service.dart';
import 'package:http/http.dart' as http;
import '../../../core/config/api_config.dart';
import '../models/normal_record.dart';

class OfficialNormalRecordRepository {
  Future<Map<String, String>> _headers() async {
    final auth = AuthService();
    await auth.tryAutoLogin();
    return {'Content-Type': 'application/json', ...auth.authHeaders};
  }

  final String _baseUrl = ApiConfig.matchingBaseUrl;

  Future<String> createRecord(NormalRecord record) async {
    final response = await http.post(
      Uri.parse('$_baseUrl/api/normal-records'),
      headers: await _headers(),
      body: jsonEncode({
        'incident_id': record.incidentId,
        'name': record.name,
        'age': record.age,
        'photoUrl': record.photoUrl,
        'campId': record.campId,
        'campName': record.campName,
        'officerUid': record.officerUid,
        'officerName': record.officerName,
        'officerContact': record.officerContact,
        'status': record.status.name,
        'additionalDetails': record.additionalDetails,
        'foundAt': record.foundAt.toIso8601String(),
      }),
    ).timeout(const Duration(seconds: 15));

    if (response.statusCode == 200) {
      final data = jsonDecode(response.body);
      return data['id'] ?? '';
    }
    return '';
  }

  Future<List<NormalRecord>> getRecentRecords() async {
    final response = await http
        .get(Uri.parse('$_baseUrl/api/normal-records/list'), headers: await _headers())
        .timeout(const Duration(seconds: 15));

    if (response.statusCode == 200) {
      final List data = jsonDecode(response.body);
      return data.map((e) => NormalRecord.fromMap(e['id'], e)).toList();
    }
    return [];
  }

  Future<List<NormalRecord>> searchRecords({
    String? name,
    int? age,
    String? campId,
    NormalRecordStatus? status,
  }) async {
    final records = await getRecentRecords();
    return records.where((r) {
      if (name != null && name.isNotEmpty && !r.name.toLowerCase().contains(name.toLowerCase())) return false;
      if (age != null && r.age != age) return false;
      if (campId != null && r.campId != campId) return false;
      if (status != null && r.status != status) return false;
      return true;
    }).toList();
  }

  Future<NormalRecord?> getRecordById(String id) async {
    final response = await http
        .get(Uri.parse('$_baseUrl/api/normal-records/$id'), headers: await _headers())
        .timeout(const Duration(seconds: 15));

    if (response.statusCode == 200) {
      final data = jsonDecode(response.body);
      return NormalRecord.fromMap(data['id'], data);
    }
    return null;
  }

  Future<void> updateStatus(String recordId, NormalRecordStatus status) async {
    await http.patch(
      Uri.parse('$_baseUrl/api/normal-records/$recordId/status'),
      headers: await _headers(),
      body: jsonEncode({'status': status.name}),
    ).timeout(const Duration(seconds: 15));
  }
}
