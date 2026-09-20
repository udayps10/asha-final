package com.aasha.web.service;

import com.aasha.web.entity.NormalRecord;
import com.aasha.web.entity.CriticalRecord;
import com.aasha.web.repository.NormalRecordRepository;
import com.aasha.web.repository.CriticalRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class RecordManagementService {
    private final NormalRecordRepository normalRepo;
    private final CriticalRecordRepository criticalRepo;
    private final NotificationService notificationService;
    private final IncidentService incidentService;

    public RecordManagementService(NormalRecordRepository normalRepo, CriticalRecordRepository criticalRepo,
            NotificationService notificationService, IncidentService incidentService) {
        this.normalRepo = normalRepo;
        this.criticalRepo = criticalRepo;
        this.notificationService = notificationService;
        this.incidentService = incidentService;
    }

    // ==================== NORMAL RECORDS ====================

    public List<NormalRecord> listNormalRecords() {
        return normalRepo.findTop20ByOrderByCreatedAtDesc();
    }

    public java.util.Optional<NormalRecord> getNormalRecord(String id) {
        return normalRepo.findById(id);
    }

    public NormalRecord createNormalRecord(NormalRecord record) {
        incidentService.requireActiveSearchable(record.getIncidentId());
        record.setId(UUID.randomUUID().toString());
        NormalRecord saved = normalRepo.save(record);

        notificationService.onNewRecordCreated(
            saved.getId(), "NORMAL", saved.getName(), saved.getAge(),
            saved.getCampName(), saved.getOfficerName(), saved.getOfficerContact()
        );

        return saved;
    }

    public NormalRecord updateNormalRecord(String id, NormalRecord record) {
        record.setId(id);
        return normalRepo.save(record);
    }

    public boolean updateNormalStatus(String id, String status) {
        var record = normalRepo.findById(id);
        if (record.isEmpty()) return false;
        NormalRecord r = record.get();
        r.setStatus(status);
        normalRepo.save(r);
        return true;
    }

    public void deleteNormalRecord(String id) {
        normalRepo.deleteById(id);
    }

    // ==================== CRITICAL RECORDS ====================

    public List<CriticalRecord> listCriticalRecords() {
        return criticalRepo.findTop20ByOrderByCreatedAtDesc();
    }

    public java.util.Optional<CriticalRecord> getCriticalRecord(String id) {
        return criticalRepo.findById(id);
    }

    public CriticalRecord createCriticalRecord(CriticalRecord record) {
        incidentService.requireActiveSearchable(record.getIncidentId());
        record.setId(UUID.randomUUID().toString());
        CriticalRecord saved = criticalRepo.save(record);

        notificationService.onNewRecordCreated(
            saved.getId(), "CRITICAL", saved.getName(), saved.getAge(),
            saved.getCampName(), saved.getOfficerName(), saved.getOfficerContact()
        );

        return saved;
    }

    public CriticalRecord updateCriticalRecord(String id, CriticalRecord record) {
        record.setId(id);
        return criticalRepo.save(record);
    }

    public boolean updateCriticalStatus(String id, String status) {
        var record = criticalRepo.findById(id);
        if (record.isEmpty()) return false;
        CriticalRecord r = record.get();
        r.setStatus(status);
        criticalRepo.save(r);
        return true;
    }

    public void deleteCriticalRecord(String id) {
        criticalRepo.deleteById(id);
    }

    @Transactional
    public int syncNormalRecords(List<NormalRecord> records) {
        for (NormalRecord record : records) {
            incidentService.requireActiveSearchable(record.getIncidentId());
            if (record.getId() == null || record.getId().isEmpty()) {
                record.setId(UUID.randomUUID().toString());
            }
            normalRepo.save(record);
        }
        return records.size();
    }

    @Transactional
    public int syncCriticalRecords(List<CriticalRecord> records) {
        for (CriticalRecord record : records) {
            incidentService.requireActiveSearchable(record.getIncidentId());
            if (record.getId() == null || record.getId().isEmpty()) {
                record.setId(UUID.randomUUID().toString());
            }
            criticalRepo.save(record);
        }
        return records.size();
    }
}
