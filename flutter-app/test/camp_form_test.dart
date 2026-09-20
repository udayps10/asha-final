import 'package:aasha/core/app_state.dart';
import 'package:aasha/data/models/app_user.dart';
import 'package:aasha/data/models/camp.dart';
import 'package:aasha/data/repositories/camp_repository.dart';
import 'package:aasha/features/official/presentation/add_camp_screen.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';

class OfficialState extends ChangeNotifier implements AppState {
  @override
  AppUser get userProfile => AppUser(id: 'official', name: 'Officer', email: 'official@example.test', role: UserRole.official);
  @override
  dynamic get firebaseUser => CampOfficer();
  @override
  dynamic noSuchMethod(Invocation invocation) => super.noSuchMethod(invocation);
}
class CampOfficer { String get uid => 'official'; }
class RejectingCampRepository extends CampRepository {
  int writes = 0;
  @override
  Future<void> updateCamp(Camp camp) async { writes++; throw StateError('Offline'); }
}

void main() {
  testWidgets('invalid occupancy is blocked; failed save keeps the official form open', (tester) async {
    final state = OfficialState();
    final repo = RejectingCampRepository();
    await tester.pumpWidget(ChangeNotifierProvider<AppState>.value(value: state,
      child: MaterialApp(home: AddCampScreen(repository: repo, camp: Camp(
        id: 'a', name: 'Camp A', locationName: 'Town', address: 'School',
        contactNumber: '123', officerName: 'Officer', officerUid: 'official',
        maximumCapacity: 100, currentOccupancy: 78,
      )))));
    final occupancy = find.widgetWithText(TextFormField, 'Current occupancy');
    await tester.ensureVisible(occupancy);
    await tester.enterText(occupancy, '101');
    await tester.ensureVisible(find.text('Update Camp'));
    await tester.tap(find.text('Update Camp'));
    await tester.pumpAndSettle();
    expect(repo.writes, 0);
    expect(find.text('Occupancy cannot exceed capacity'), findsOneWidget);
    await tester.ensureVisible(occupancy);
    await tester.enterText(occupancy, '80');
    await tester.ensureVisible(find.text('Update Camp'));
    await tester.tap(find.text('Update Camp'));
    await tester.pumpAndSettle();
    expect(repo.writes, 1);
    expect(find.byType(AddCampScreen), findsOneWidget);
    expect(find.textContaining('Error saving camp'), findsOneWidget);
    expect(tester.takeException(), isNull);
  });
}
