import 'dart:convert';
import 'package:aasha/data/models/camp.dart';
import 'package:aasha/data/repositories/camp_repository.dart';
import 'package:aasha/data/local/database/app_database.dart' as local;
import 'package:aasha/data/local/repositories/local_camp_repository.dart';
import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:shared_preferences/shared_preferences.dart';

Camp sample({int? capacity, int? occupancy, bool active = false}) => Camp(
  id: 'a',
  name: 'Camp A',
  locationName: 'Town',
  address: 'School Road',
  contactNumber: '123',
  officerName: 'Officer',
  officerUid: 'official',
  maximumCapacity: capacity,
  currentOccupancy: occupancy,
  active: active,
);

void main() {
  test('version 5 cache upgrades without losing existing camps', () async {
    final db = local.AppDatabase(NativeDatabase.memory(setup: (sqlite) {
      sqlite.execute('''CREATE TABLE camps (
        id TEXT PRIMARY KEY, owner_uid TEXT, name TEXT NOT NULL,
        location_name TEXT NOT NULL, address TEXT NOT NULL, latitude REAL,
        longitude REAL, location_accuracy REAL, contact_number TEXT NOT NULL,
        officer_name TEXT NOT NULL, officer_uid TEXT NOT NULL, active INTEGER NOT NULL DEFAULT 1,
        created_at INTEGER, updated_at INTEGER)''');
      sqlite.execute("INSERT INTO camps (id, owner_uid, name, location_name, address, contact_number, officer_name, officer_uid) VALUES ('legacy', 'official', 'Existing camp', 'Town', 'School', '123', 'Officer', 'official')");
      sqlite.execute('PRAGMA user_version = 5');
    }));
    addTearDown(db.close);
    final camp = await LocalCampRepository(db, ownerUid: 'official').getById('legacy');
    expect(camp?.name, 'Existing camp');
    expect(camp?.active, true);
    expect(camp?.availableSpaces, isNull);
  });

  setUp(
    () => SharedPreferences.setMockInitialValues({
      'auth_token': 'test-token',
      'auth_uid': 'official',
    }),
  );

  test('old camps remain unknown and full camps do not divide by zero', () {
    expect(sample().availableSpaces, isNull);
    expect(sample().capacityStatus, 'Capacity not set');
    expect(sample(capacity: 0, occupancy: 0).capacityStatus, 'Full');
    expect(sample(capacity: 100, occupancy: 78).availableSpaces, 22);
    expect(sample(capacity: 100, occupancy: 78).capacityStatus, 'Nearly full');
    expect(sample(capacity: 100, occupancy: 20).capacityStatus, 'Available');
  });

  test(
    'official list uses authenticated endpoint including inactive camps',
    () async {
      final repo = CampRepository(
        client: MockClient((request) async {
          expect(request.url.path, '/api/camps/list');
          expect(request.headers['Authorization'], 'Bearer test-token');
          return http.Response(
            jsonEncode([
              {'id': 'a', ...sample(capacity: 100, occupancy: 78).toMap()},
            ]),
            200,
          );
        }),
      );
      final camps = await repo.getAllCamps();
      expect(camps.single.active, false);
      expect(camps.single.availableSpaces, 22);
    },
  );

  test(
    'public list filters inactive camps and accepts an empty list',
    () async {
      final repo = CampRepository(
        client: MockClient(
          (request) async => http.Response(
            jsonEncode([
              {'id': 'a', ...sample().toMap()},
            ]),
            200,
          ),
        ),
      );
      expect(await repo.getActiveCamps(), isEmpty);
      expect(
        await CampRepository(
          client: MockClient((_) async => http.Response('[]', 200)),
        ).getActiveCamps(),
        isEmpty,
      );
    },
  );

  test(
    'failed camp saves never report success and preserve form data in payload',
    () async {
      final repo = CampRepository(
        client: MockClient((request) async {
          final body = jsonDecode(request.body);
          expect(body['maximumCapacity'], 100);
          expect(body['currentOccupancy'], 78);
          expect(body['active'], false);
          expect(body['address'], 'School Road');
          expect(request.headers['Authorization'], 'Bearer test-token');
          return http.Response('{}', 500);
        }),
      );
      await expectLater(
        repo.updateCamp(sample(capacity: 100, occupancy: 78)),
        throwsStateError,
      );
      await expectLater(
        repo.createCamp(sample(capacity: 100, occupancy: 78)),
        throwsStateError,
      );
    },
  );

  test(
    'local cache preserves counts and removes deactivated camps from active lookup',
    () async {
      final db = local.AppDatabase(NativeDatabase.memory());
      addTearDown(db.close);
      final cache = LocalCampRepository(db, ownerUid: 'official');
      await cache.insertOrUpdate(
        sample(capacity: 100, occupancy: 78, active: true),
      );
      expect((await cache.getById('a'))?.availableSpaces, 22);
      await cache.markInactive('a');
      expect(await cache.getActive(), isEmpty);
      expect((await cache.getById('a'))?.currentOccupancy, 78);
    },
  );
}
