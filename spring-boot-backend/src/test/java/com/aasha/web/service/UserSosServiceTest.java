package com.aasha.web.service;

import com.aasha.web.dto.SosRequest;
import com.aasha.web.entity.UserSos;
import com.aasha.web.repository.UserSosRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSosServiceTest {
    @Mock UserSosRepository repository;
    @Mock com.aasha.web.repository.UserRepository userRepository;
    @Mock ActivityLogService activity;
    @org.junit.jupiter.api.BeforeEach void injectAudit() { org.springframework.test.util.ReflectionTestUtils.setField(service,"activity",activity); }
    @InjectMocks UserSosService service;

    @org.junit.jupiter.api.BeforeEach
    void injectFieldDependency() {
        org.springframework.test.util.ReflectionTestUtils.setField(service, "userRepository", userRepository);
    }

    @Test
    void bindsAuthenticatedUserAndSetsReceivedStatus() {
        when(repository.findById("sos-1")).thenReturn(Optional.empty());
        when(repository.save(any(UserSos.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(validRequest(), "authenticated-user");

        var saved = org.mockito.ArgumentCaptor.forClass(UserSos.class);
        org.mockito.Mockito.verify(repository).save(saved.capture());
        assertEquals("authenticated-user", saved.getValue().getUserUid());
        assertEquals("RECEIVED", saved.getValue().getStatus());
        assertEquals("sos-1", response.id());
    }

    @Test
    void returnsExistingRecordForIdempotentRetry() {
        UserSos existing = saved("owner");
        when(repository.findById("sos-1")).thenReturn(Optional.of(existing));

        var response = service.create(validRequest(), "owner");

        assertEquals("sos-1", response.id());
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void rejectsSameIdForAnotherUser() {
        when(repository.findById("sos-1")).thenReturn(Optional.of(saved("other-user")));

        assertThrows(UserSosService.SosConflictException.class,
                () -> service.create(validRequest(), "authenticated-user"));
    }

    @Test
    void rejectsInvalidCoordinatesAndAccuracy() {
        SosRequest invalidLatitude = validRequest();
        invalidLatitude.setLatitude(91.0);
        assertThrows(IllegalArgumentException.class,
                () -> service.create(invalidLatitude, "authenticated-user"));

        SosRequest invalidAccuracy = validRequest();
        invalidAccuracy.setAccuracy(-1.0);
        assertThrows(IllegalArgumentException.class,
                () -> service.create(invalidAccuracy, "authenticated-user"));
    }

    @Test
    void onlyAllowsForwardStatusTransitions() {
        UserSos received = saved("owner");
        when(repository.findById("sos-1")).thenReturn(Optional.of(received));
        var acknowledge = new com.aasha.web.dto.SosStatusRequest();
        acknowledge.setStatus("ACKNOWLEDGED");
        when(repository.save(any(UserSos.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("ACKNOWLEDGED", service.updateStatus("sos-1", acknowledge).status());

        var invalid = new com.aasha.web.dto.SosStatusRequest();
        invalid.setStatus("RECEIVED");
        assertThrows(IllegalArgumentException.class,
                () -> service.updateStatus("sos-1", invalid));
    }

    private SosRequest validRequest() {
        SosRequest request = new SosRequest();
        request.setId("sos-1");
        request.setLatitude(19.1);
        request.setLongitude(72.9);
        request.setAccuracy(8.0);
        return request;
    }

    private UserSos saved(String userUid) {
        UserSos sos = new UserSos();
        sos.setId("sos-1");
        sos.setUserUid(userUid);
        sos.setLatitude(19.1);
        sos.setLongitude(72.9);
        sos.setAccuracy(8.0);
        sos.setStatus("RECEIVED");
        return sos;
    }

    @Test void assignsApprovedOfficialAndReturnsAssignment() {
        UserSos sos = saved("owner"); sos.setStatus("RECEIVED");
        var officer = new com.aasha.web.entity.AppUser(); officer.setUid("official"); officer.setRole("official"); officer.setApproved(true);
        when(repository.findById("sos-1")).thenReturn(Optional.of(sos));
        when(userRepository.findById("official")).thenReturn(Optional.of(officer));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals("official", service.assignOfficer("sos-1", "official").assignedOfficerUid());
        assertEquals("RECEIVED", sos.getStatus());
    }
    @Test void rejectsUnapprovedOfficerAndClosedSos() {
        UserSos sos = saved("owner"); sos.setStatus("RECEIVED");
        var officer = new com.aasha.web.entity.AppUser(); officer.setRole("official"); officer.setApproved(false);
        when(repository.findById("sos-1")).thenReturn(Optional.of(sos));
        when(userRepository.findById("official")).thenReturn(Optional.of(officer));
        assertThrows(IllegalArgumentException.class, () -> service.assignOfficer("sos-1", "official"));
        officer.setApproved(true); sos.setStatus("RESOLVED");
        assertThrows(IllegalArgumentException.class, () -> service.assignOfficer("sos-1", "official"));
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).save(any());
    }
    @Test void rejectsMissingOfficerId() {
        assertThrows(IllegalArgumentException.class, () -> service.assignOfficer("sos-1", null));
        org.mockito.Mockito.verifyNoInteractions(repository, userRepository);
    }

 @Test void statusChangesRecordTimes() {
  UserSos sos=saved("owner");sos.setStatus("RECEIVED");when(repository.findById("sos-1")).thenReturn(Optional.of(sos));
  when(repository.save(any())).thenAnswer(i->i.getArgument(0));
  var request=new com.aasha.web.dto.SosStatusRequest();request.setStatus("ACKNOWLEDGED");
  var acknowledged=service.updateStatus("sos-1",request);org.junit.jupiter.api.Assertions.assertNotNull(acknowledged.acknowledgedAt());
  request.setStatus("RESOLVED");var resolved=service.updateStatus("sos-1",request);
  org.junit.jupiter.api.Assertions.assertNotNull(resolved.resolvedAt());assertEquals(acknowledged.acknowledgedAt(),resolved.acknowledgedAt());
 }
}
