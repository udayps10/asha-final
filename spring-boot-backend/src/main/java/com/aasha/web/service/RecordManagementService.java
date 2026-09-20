package com.aasha.web.service;

import com.aasha.web.entity.NormalRecord;
import com.aasha.web.entity.CriticalRecord;
import com.aasha.web.repository.NormalRecordRepository;
import com.aasha.web.repository.CriticalRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import java.util.Set;
import java.util.Locale;
import com.aasha.web.repository.CampRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@org.springframework.transaction.annotation.Transactional
public class RecordManagementService {
    @org.springframework.beans.factory.annotation.Autowired
    private ActivityLogService activity;
    private final NormalRecordRepository normalRepo;
    private final CriticalRecordRepository criticalRepo;
    private final NotificationService notificationService;
    private final IncidentService incidentService;
    private final CampRepository camps;

    public RecordManagementService(NormalRecordRepository normalRepo, CriticalRecordRepository criticalRepo,
            NotificationService notificationService, IncidentService incidentService, CampRepository camps) {
        this.normalRepo = normalRepo;
        this.criticalRepo = criticalRepo;
        this.notificationService = notificationService;
        this.incidentService = incidentService;
        this.camps = camps;
    }

    // ==================== NORMAL RECORDS ====================

    public List<NormalRecord> listNormalRecords() {
        return normalRepo.findTop20ByOrderByCreatedAtDesc();
    }

    public java.util.Optional<NormalRecord> getNormalRecord(String id) {
        return normalRepo.findById(id);
    }

    public NormalRecord createNormalRecord(NormalRecord record) {
        requireIncident(record.getIncidentId());
        validateNormal(record);
        record.setId(UUID.randomUUID().toString());
        NormalRecord saved = normalRepo.save(record);
        activity.record("CREATE_RECORD", "NORMAL", saved.getId());

        notificationService.onNewRecordCreated(
            saved.getId(), "NORMAL", saved.getName(), saved.getAge(),
            saved.getCampName(), saved.getOfficerName(), saved.getOfficerContact()
        );

        return saved;
    }

    public NormalRecord updateNormalRecord(String id, NormalRecord record) {
        record.setId(id);
        var existing = normalRepo.findById(id);
        if (existing.isPresent()) {
            record.setCreatedAt(existing.get().getCreatedAt());
            if (record.getIncidentId() == null) record.setIncidentId(existing.get().getIncidentId());
            if (!java.util.Objects.equals(record.getIncidentId(), existing.get().getIncidentId())) requireIncident(record.getIncidentId());
        } else {
            requireIncident(record.getIncidentId());
        }
        validateNormal(record);
        NormalRecord saved = normalRepo.save(record);
        activity.record("SAVE_RECORD", "NORMAL", saved.getId());
        return saved;
    }

    public boolean updateNormalStatus(String id, String status) {
        var record = normalRepo.findById(id);
        if (record.isEmpty()) return false;
        NormalRecord r = record.get();
        r.setStatus(validateStatus(status, NORMAL_STATUSES));
        normalRepo.save(r);
        activity.record("STATUS_" + status, "NORMAL", id);
        return true;
    }

    public void deleteNormalRecord(String id) {
        normalRepo.deleteById(id);
        activity.record("DELETE_RECORD", "NORMAL", id);
    }

    // ==================== CRITICAL RECORDS ====================

    public List<CriticalRecord> listCriticalRecords() {
        return criticalRepo.findTop20ByOrderByCreatedAtDesc();
    }

    public java.util.Optional<CriticalRecord> getCriticalRecord(String id) {
        return criticalRepo.findById(id);
    }

    public CriticalRecord createCriticalRecord(CriticalRecord record) {
        requireIncident(record.getIncidentId());
        validateCritical(record);
        record.setId(UUID.randomUUID().toString());
        CriticalRecord saved = criticalRepo.save(record);
        activity.record("CREATE_RECORD", "CRITICAL", saved.getId());

        notificationService.onNewRecordCreated(
            saved.getId(), "CRITICAL", saved.getName(), saved.getAge(),
            saved.getCampName(), saved.getOfficerName(), saved.getOfficerContact()
        );

        return saved;
    }

    public CriticalRecord updateCriticalRecord(String id, CriticalRecord record) {
        record.setId(id);
        var existing = criticalRepo.findById(id);
        if (existing.isPresent()) {
            record.setCreatedAt(existing.get().getCreatedAt());
            if (record.getIncidentId() == null) record.setIncidentId(existing.get().getIncidentId());
            if (!java.util.Objects.equals(record.getIncidentId(), existing.get().getIncidentId())) requireIncident(record.getIncidentId());
        } else {
            requireIncident(record.getIncidentId());
        }
        validateCritical(record);
        CriticalRecord saved = criticalRepo.save(record);
        activity.record("SAVE_RECORD", "CRITICAL", saved.getId());
        return saved;
    }

    public boolean updateCriticalStatus(String id, String status) {
        var record = criticalRepo.findById(id);
        if (record.isEmpty()) return false;
        CriticalRecord r = record.get();
        r.setStatus(validateStatus(status, CRITICAL_STATUSES));
        criticalRepo.save(r);
        activity.record("STATUS_" + status, "CRITICAL", id);
        return true;
    }

    public void deleteCriticalRecord(String id) {
        criticalRepo.deleteById(id);
        activity.record("DELETE_RECORD", "CRITICAL", id);
    }

    @Transactional
    public int syncNormalRecords(List<NormalRecord> records) {
        for (NormalRecord record : records) {
            if (record.getId() == null || record.getId().isEmpty()) record.setId(UUID.randomUUID().toString());
            updateNormalRecord(record.getId(), record);
        }
        return records.size();
    }

    @Transactional
    public int syncCriticalRecords(List<CriticalRecord> records) {
        for (CriticalRecord record : records) {
            if (record.getId() == null || record.getId().isEmpty()) record.setId(UUID.randomUUID().toString());
            updateCriticalRecord(record.getId(), record);
        }
        return records.size();
    }

    private static final Set<String> NORMAL_STATUSES = Set.of("FOUND", "AT_CAMP", "IDENTIFIED", "UNITED_WITH_FAMILY");
    private static final Set<String> CRITICAL_STATUSES = Set.of("UNIDENTIFIED", "CRITICAL", "IDENTIFIED", "CONFIRMED_DECEASED", "RELEASED_TO_FAMILY");

    private void requireIncident(String id) {
        if (id == null || id.isBlank()) throw badRequest("incident_id is required");
        try { incidentService.requireActiveSearchable(id); }
        catch (IllegalArgumentException exception) { throw badRequest(exception.getMessage()); }
    }

    private void validateFields(String name, Integer age, String campId) {
        if (name == null || name.isBlank() || name.length() > 255) throw badRequest("Enter a name of 1 to 255 characters; use Unknown if unidentified");
        if (age != null && age < 0) throw badRequest("Age cannot be negative");
        if (campId != null && !campId.isBlank() && !camps.existsById(campId)) throw badRequest("Selected camp does not exist");
    }

    private String validateStatus(String status, Set<String> allowed) {
        if (status == null || !allowed.contains(status.trim().toUpperCase(Locale.ROOT))) throw badRequest("Invalid record status");
        return status.trim().toUpperCase(Locale.ROOT);
    }

    private void validateNormal(NormalRecord record) {
        validateFields(record.getName(), record.getAge(), record.getCampId());
        record.setStatus(validateStatus(record.getStatus(), NORMAL_STATUSES));
    }

    private void validateCritical(CriticalRecord record) {
        validateFields(record.getName(), record.getAge(), record.getCampId());
        record.setStatus(validateStatus(record.getStatus(), CRITICAL_STATUSES));
        Double latitude = record.getFoundLatitude();
        Double longitude = record.getFoundLongitude();
        if (latitude == null && longitude == null) return;
        if (latitude == null || longitude == null || !Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw badRequest("Provide valid latitude and longitude together");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
