import 'package:aasha/core/utils/location_service.dart';
import 'package:aasha/core/app_state.dart';
import 'package:aasha/features/emergency/data/emergency_repository.dart';
import 'package:aasha/features/emergency/data/models/user_sos.dart';
import 'package:aasha/features/emergency/presentation/sos_screen.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';

class UnavailableLocation extends LocationService {
  UnavailableLocation(this.permission);
  final LocationPermissionStatus permission;
  bool settingsOpened = false;

  @override
  Future<LocationPermissionStatus> checkAndRequestPermission() async => permission;

  @override
  Future<void> openLocationSettings() async { settingsOpened = true; }

  @override
  Future<void> openAppSettings() async { settingsOpened = true; }

  @override
  Future<LocationResult?> getCurrentLocation() async =>
      LocationResult(latitude: 0, longitude: 0, accuracy: 10);
}

class TestSosState extends ChangeNotifier implements AppState {
  @override
  String? get uid => 'test-user';
  @override
  dynamic noSuchMethod(Invocation invocation) => super.noSuchMethod(invocation);
}

class TestSosRepository implements EmergencyRepository {
  TestSosRepository(this.delivery);
  final SosDeliveryState delivery;
  int calls = 0;
  @override
  Future<SosSubmissionResult> submitSos(UserSos sos) async {
    calls++;
    return SosSubmissionResult(state: delivery, message: 'Test response');
  }
  @override
  dynamic noSuchMethod(Invocation invocation) => super.noSuchMethod(invocation);
}

void main() {
  for (final delivery in SosDeliveryState.values) {
    testWidgets('SOS retry respects $delivery delivery state', (tester) async {
      final repository = TestSosRepository(delivery);
      final state = TestSosState();
      await tester.pumpWidget(ChangeNotifierProvider<AppState>.value(
        value: state,
        child: MaterialApp(home: SosScreen(
          repository: repository,
          locationService: UnavailableLocation(LocationPermissionStatus.granted),
        )),
      ));
      await tester.tap(find.text('SEND SOS'));
      await tester.pumpAndSettle();
      await tester.tap(find.descendant(of: find.byType(AlertDialog), matching: find.text('SEND SOS')));
      await tester.pumpAndSettle();
      expect(repository.calls, 1);
      final button = tester.widget<FilledButton>(find.byType(FilledButton));
      expect(button.onPressed != null, delivery == SosDeliveryState.failed);
      await tester.pumpWidget(const SizedBox());
      state.dispose();
    });
  }
  for (final permission in [LocationPermissionStatus.serviceDisabled, LocationPermissionStatus.deniedForever]) {
    testWidgets('SOS explains $permission without submitting a signal', (tester) async {
      final location = UnavailableLocation(permission);
      await tester.pumpWidget(MaterialApp(home: SosScreen(locationService: location)));
      await tester.tap(find.text('SEND SOS'));
      await tester.pumpAndSettle();
      final label = permission == LocationPermissionStatus.serviceDisabled
          ? 'Turn on location' : 'Open app settings';
      expect(find.text(label), findsOneWidget);
      expect(find.text('Send emergency SOS?'), findsNothing);
      await tester.tap(find.text(label));
      expect(location.settingsOpened, isTrue);
      expect(tester.widget<FilledButton>(find.byType(FilledButton)).onPressed, isNotNull);
    });
  }
}
