package com.aasha.web.service;
import com.aasha.web.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import com.aasha.web.dto.SosRequest;
import com.aasha.web.dto.SosResponse;
import com.aasha.web.dto.SosStatusRequest;
import com.aasha.web.entity.UserSos;
import com.aasha.web.repository.UserSosRepository;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
@org.springframework.transaction.annotation.Transactional
public class UserSosService {
    @org.springframework.beans.factory.annotation.Autowired
    private ActivityLogService activity;
    @Autowired
    private UserRepository userRepository;
    private final UserSosRepository repository;
    public SosResponse assignOfficer(String sosId, String officerUid) {
        if (officerUid == null || officerUid.isBlank()) {
            throw new IllegalArgumentException("Officer ID is required");
        }

        var sos = repository.findById(sosId)
                .orElseThrow(() -> new SosNotFoundException(sosId));

        var officer = userRepository.findById(officerUid.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException("Officer not found"));

        if (!"official".equalsIgnoreCase(officer.getRole())
                || !Boolean.TRUE.equals(officer.getApproved()) || !officer.isEnabled()) {
            throw new IllegalArgumentException(
                    "Select an approved official"
            );
        }

        if ("RESOLVED".equals(sos.getStatus())
                || "CANCELLED".equals(sos.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot assign a closed SOS"
            );
        }

        sos.setAssignedOfficerUid(officer.getUid());

        UserSos saved = repository.save(sos);
        activity.record("ASSIGN_SOS", "SOS", saved.getId());
        return SosResponse.from(saved);
    }
    public UserSosService(UserSosRepository repository) {
        this.repository = repository;
    }

    public SosResponse create(SosRequest request, String authenticatedUid) {
        validate(request);
        var existing = repository.findById(request.getId());
        if (existing.isPresent()) {
            if (!existing.get().getUserUid().equals(authenticatedUid)) {
                throw new SosConflictException("SOS ID already belongs to another user");
            }
            return SosResponse.from(existing.get());
        }

        UserSos sos = new UserSos();
        sos.setId(request.getId());
        sos.setUserUid(authenticatedUid);
        sos.setLatitude(request.getLatitude());
        sos.setLongitude(request.getLongitude());
        sos.setAccuracy(request.getAccuracy());
        sos.setMessage(request.getMessage());
        sos.setCreatedAt(request.getCreatedAt());
        sos.setStatus("RECEIVED");
        UserSos saved = repository.save(sos);
        activity.record("SAVE_SOS_" + saved.getStatus(), "SOS", saved.getId());
        return SosResponse.from(saved);
    }

    public List<SosResponse> all() {
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .map(SosResponse::from).toList();
    }

    public List<SosResponse> all(String status) {
        var records = status == null || status.isBlank()
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByStatusOrderByCreatedAtDesc(status.toUpperCase());
        return records.stream().map(SosResponse::from).toList();
    }

    public SosResponse get(String id) {
        return repository.findById(id).map(SosResponse::from)
                .orElseThrow(() -> new SosNotFoundException(id));
    }

    public SosResponse updateStatus(String id, SosStatusRequest request) {
        var sos = repository.findById(id)
                .orElseThrow(() -> new SosNotFoundException(id));
        if (request.getStatus() == null || request.getStatus().isBlank()) {
            throw new IllegalArgumentException("status is required");
        }
        var next = request.getStatus().trim().toUpperCase();
        if (!isAllowedTransition(sos.getStatus(), next)) {
            throw new IllegalArgumentException(
                    "Invalid SOS status transition: " + sos.getStatus() + " -> " + next);
        }
        var now = java.time.LocalDateTime.now();
        if ("ACKNOWLEDGED".equals(next)) sos.setAcknowledgedAt(now);
        if ("RESOLVED".equals(next)) sos.setResolvedAt(now);
        if ("CANCELLED".equals(next)) sos.setCancelledAt(now);
        sos.setStatus(next);
        UserSos saved = repository.save(sos);
        activity.record("SAVE_SOS_" + saved.getStatus(), "SOS", saved.getId());
        return SosResponse.from(saved);
    }

    private boolean isAllowedTransition(String current, String next) {
        return switch (current) {
            case "RECEIVED" -> next.equals("ACKNOWLEDGED")
                    || next.equals("RESOLVED") || next.equals("CANCELLED");
            case "ACKNOWLEDGED" -> next.equals("RESOLVED") || next.equals("CANCELLED");
            default -> false;
        };
    }

    private void validate(SosRequest request) {
        if (!Double.isFinite(request.getLatitude()) || !Double.isFinite(request.getLongitude())
                || !Double.isFinite(request.getAccuracy())) {
            throw new IllegalArgumentException("coordinates and accuracy must be finite");
        }
        if ((request.getLatitude() < -90 || request.getLatitude() > 90)
                || (request.getLongitude() < -180 || request.getLongitude() > 180)) {
            throw new IllegalArgumentException("coordinates are outside valid ranges");
        }
        if (request.getAccuracy() < 0) {
            throw new IllegalArgumentException("accuracy must be non-negative");
        }
    }

    public static class SosConflictException extends RuntimeException {
        public SosConflictException(String message) { super(message); }
    }

    public static class SosNotFoundException extends RuntimeException {
        public SosNotFoundException(String id) { super("SOS not found: " + id); }
    }
}