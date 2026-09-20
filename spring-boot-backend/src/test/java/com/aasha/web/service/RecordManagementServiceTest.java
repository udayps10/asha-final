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
    CampRepository camps = mock(CampRepository.class);
    RecordManagementService service = new RecordManagementService(normal, critical, notifications, incidents, camps);

    @org.junit.jupiter.api.BeforeEach void injectAudit() { when(normal.save(any())).thenAnswer(i -> i.getArgument(0)); when(critical.save(any())).thenAnswer(i -> i.getArgument(0)); org.springframework.test.util.ReflectionTestUtils.setField(service,"activity", mock(ActivityLogService.class)); }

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

        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createNormalRecord(new NormalRecord()));
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createCriticalRecord(new CriticalRecord()));
        verifyNoInteractions(normal, critical, notifications);
    }
    @Test void offlinePutPreservesClientGeneratedIds() {
        NormalRecord n = new NormalRecord(); CriticalRecord c = new CriticalRecord();
        n.setName("Person"); n.setIncidentId("incident"); c.setName("Unknown"); c.setIncidentId("incident");
        service.updateNormalRecord("offline-normal", n); service.updateCriticalRecord("offline-critical", c);
        assertEquals("offline-normal", n.getId()); assertEquals("offline-critical", c.getId());
        verify(normal).save(n); verify(critical).save(c);
    }
    @Test void bulkSyncRetainsExistingIdsAndAssignsMissingIds() {
        NormalRecord n = new NormalRecord(); n.setId("client-id"); n.setName("Person"); n.setIncidentId("incident");
        CriticalRecord c = new CriticalRecord(); c.setName("Unknown"); c.setIncidentId("incident");
        assertEquals(1, service.syncNormalRecords(List.of(n)));
        assertEquals(1, service.syncCriticalRecords(List.of(c)));
        assertEquals("client-id", n.getId()); assertNotNull(c.getId());
    }
    @Test void missingStatusTargetsAreNotInserted() {
        assertFalse(service.updateNormalStatus("missing", "UNITED_WITH_FAMILY"));
        assertFalse(service.updateCriticalStatus("missing", "identified"));
        verify(normal, never()).save(any()); verify(critical, never()).save(any());
    }
    @Test void statusUpdatesRetainOtherFields() {
        NormalRecord n = new NormalRecord(); n.setName("Keep name");
        CriticalRecord c = new CriticalRecord(); c.setName("Keep name");
        when(normal.findById("n")).thenReturn(Optional.of(n));
        when(critical.findById("c")).thenReturn(Optional.of(c));
        assertTrue(service.updateNormalStatus("n", "UNITED_WITH_FAMILY"));
        assertTrue(service.updateCriticalStatus("c", "identified"));
        assertEquals("Keep name", n.getName()); assertEquals("Keep name", c.getName());
    }

    @Test void rejectsNegativeAgeUnknownCampAndInvalidStatus() {
        NormalRecord n = new NormalRecord(); n.setName("Person"); n.setIncidentId("incident");
        n.setAge(-1);
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createNormalRecord(n));
        n.setAge(20); n.setCampId("missing-camp");
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createNormalRecord(n));
        n.setCampId(null); n.setStatus("arbitrary");
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createNormalRecord(n));
        verify(normal, never()).save(any());
    }
    @Test void rejectsMissingNamesAndPartialCoordinates() {
        NormalRecord n = new NormalRecord(); n.setIncidentId("incident");
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createNormalRecord(n));
        CriticalRecord c = new CriticalRecord(); c.setIncidentId("incident"); c.setName("Unknown"); c.setFoundLatitude(25.0);
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createCriticalRecord(c));
        verifyNoInteractions(notifications);
        verify(critical, never()).save(any());
    }
    @Test void existingRecordPreservesIncidentAndCreationTime() {
        NormalRecord old = new NormalRecord(); old.setIncidentId("incident");
        old.setCreatedAt(java.time.LocalDateTime.of(2025, 1, 1, 0, 0));
        when(normal.findById("existing")).thenReturn(Optional.of(old));
        NormalRecord incoming = new NormalRecord(); incoming.setName("Updated");
        service.updateNormalRecord("existing", incoming);
        assertEquals(old.getIncidentId(), incoming.getIncidentId());
        assertEquals(old.getCreatedAt(), incoming.getCreatedAt());
    }
    @Test void invalidPatchDoesNotChangeExistingStatus() {
        NormalRecord n = new NormalRecord(); when(normal.findById("n")).thenReturn(Optional.of(n));
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.updateNormalStatus("n", null));
        assertEquals("AT_CAMP", n.getStatus()); verify(normal, never()).save(any());
    }
}
