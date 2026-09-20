import 'dart:io';

import 'package:aasha/data/models/camp.dart';
import 'package:aasha/data/models/disaster_record.dart';
import 'package:aasha/data/repositories/camp_repository.dart';
import 'package:aasha/features/incidents/data/incident_repository.dart';
import 'package:aasha/features/incidents/data/models/incident.dart';
import 'package:aasha/features/official/presentation/add_critical_record_screen.dart';
import 'package:aasha/features/official/presentation/add_record_screen.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

class RecoveringCamps extends CampRepository {
  int calls = 0;

  @override
  Future<List<Camp>> getActiveCamps() async {
    if (++calls == 1) throw const SocketException('Connection refused');
    return [];
  }
}

class EmptyIncidents extends IncidentRepository {
  @override
  Future<List<Incident>> getActiveSearchable() async => [];
}

void main() {
  for (final critical in [false, true]) {
    testWidgets('${critical ? 'critical' : 'normal'} form recovers after a connection failure', (tester) async {
      final camps = RecoveringCamps();
      final incidents = EmptyIncidents();
      await tester.pumpWidget(MaterialApp(home: critical
          ? AddCriticalRecordScreen(campRepository: camps, incidentRepository: incidents)
          : AddRecordScreen(type: RecordType.normal, campRepository: camps, incidentRepository: incidents)));
      await tester.pumpAndSettle();
      expect(find.byType(CircularProgressIndicator), findsNothing);
      expect(find.textContaining('Unable to load camps'), findsOneWidget);
      await tester.tap(find.text('Try again'));
      await tester.pumpAndSettle();
      expect(camps.calls, 2);
      expect(find.textContaining('Unable to load camps'), findsNothing);
      expect(find.byType(Form), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }
}
