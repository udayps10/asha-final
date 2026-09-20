package com.aasha.web.service;

import com.aasha.web.entity.*;
import com.aasha.web.repository.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecordManagementServiceTest {
    NormalRecordRepository normal = mock(NormalRecordRepository.class);
    CriticalRecordRepository critical = mock(CriticalRecordRepository.class);
    NotificationService notifications = mock(NotificationService.class);
    IncidentService incidents = mock(IncidentService.class);
    RecordManagementService service = new RecordManagementService(normal, critical, notifications, incidents);

    @Test void creationValidatesIncidentAndNotifiesForBothRecordTypes() {
        when(normal.save(any())).thenAnswer(i -> i.getArgument(0));
        when(critical.save(any())).thenAnswer(i -> i.getArgument(0));
        NormalRecord n = new NormalRecord(); n.setIncidentId("incident"); n.setName("Person");
        CriticalRecord c = new CriticalRecord(); c.setIncidentId("incident"); c.setName("Person");
        assertSame(n, service.createNormalRecord(n));
        assertSame(c, service.createCriticalRecord(c));
        assertNotNull(n.getId()); assertNotNull(c.getId());
        verify(incidents, times(2)).requireActiveSearchable("incident");
        verify(notifications).onNewRecordCreated(n.getId(), "NORMAL", n.getName(), n.getAge(), n.getCampName(), n.getOfficerName(), n.getOfficerContact());
        verify(notifications).onNewRecordCreated(c.getId(), "CRITICAL", c.getName(), c.getAge(), c.getCampName(), c.getOfficerName(), c.getOfficerContact());
    }
    @Test void invalidIncidentNeverSavesOrNotifies() {
        when(incidents.requireActiveSearchable(null)).thenThrow(new IllegalArgumentException("Required"));
        assertThrows(IllegalArgumentException.class, () -> service.createNormalRecord(new NormalRecord()));
        assertThrows(IllegalArgumentException.class, () -> service.createCriticalRecord(new CriticalRecord()));
        verifyNoInteractions(normal, critical, notifications);
    }
    @Test void offlinePutPreservesClientGeneratedIds() {
        NormalRecord n = new NormalRecord(); CriticalRecord c = new CriticalRecord();
        service.updateNormalRecord("offline-normal", n); service.updateCriticalRecord("offline-critical", c);
        assertEquals("offline-normal", n.getId()); assertEquals("offline-critical", c.getId());
        verify(normal).save(n); verify(critical).save(c);
    }
    @Test void bulkSyncRetainsExistingIdsAndAssignsMissingIds() {
        NormalRecord n = new NormalRecord(); n.setId("client-id");
        CriticalRecord c = new CriticalRecord();
        assertEquals(1, service.syncNormalRecords(List.of(n)));
        assertEquals(1, service.syncCriticalRecords(List.of(c)));
        assertEquals("client-id", n.getId()); assertNotNull(c.getId());
    }
    @Test void missingStatusTargetsAreNotInserted() {
        assertFalse(service.updateNormalStatus("missing", "reunited"));
        assertFalse(service.updateCriticalStatus("missing", "identified"));
        verify(normal, never()).save(any()); verify(critical, never()).save(any());
    }
    @Test void statusUpdatesRetainOtherFields() {
        NormalRecord n = new NormalRecord(); n.setName("Keep name");
        CriticalRecord c = new CriticalRecord(); c.setName("Keep name");
        when(normal.findById("n")).thenReturn(Optional.of(n));
        when(critical.findById("c")).thenReturn(Optional.of(c));
        assertTrue(service.updateNormalStatus("n", "reunited"));
        assertTrue(service.updateCriticalStatus("c", "identified"));
        assertEquals("Keep name", n.getName()); assertEquals("Keep name", c.getName());
    }
}
