package com.aasha.web.controller;

import com.aasha.web.entity.*;
import com.aasha.web.dto.PublicCampResponse;
import com.aasha.web.service.CampManagementService;
import com.aasha.web.service.RecordManagementService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final CampManagementService camps;
    private final RecordManagementService records;

    public ApiController(CampManagementService camps, RecordManagementService records) {
        this.camps = camps;
        this.records = records;
    }

    @GetMapping("/camps/list")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<List<Camp>> listCamps() { return ResponseEntity.ok(camps.listCamps()); }

    @GetMapping("/camps/list/active")
    public ResponseEntity<List<PublicCampResponse>> listActiveCamps() { return ResponseEntity.ok(camps.listActiveCamps()); }

    @PostMapping("/camps")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<Camp> createCamp(@RequestBody Camp camp) { return ResponseEntity.ok(camps.createCamp(camp)); }

    @PutMapping("/camps/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<Camp> updateCamp(@PathVariable String id, @RequestBody Camp camp) { return ResponseEntity.ok(camps.updateCamp(id, camp)); }

    @DeleteMapping("/camps/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<String> deleteCamp(@PathVariable String id) {
        camps.deleteCamp(id);
        return ResponseEntity.ok("Camp deleted successfully");
    }

    @PostMapping("/sync/camps")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> syncCamps(@RequestBody List<Camp> values) {
        return ResponseEntity.ok(Map.of("synced", camps.syncCamps(values)));
    }

    @GetMapping("/normal-records/list")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<NormalRecord>> listNormalRecords() { return ResponseEntity.ok(records.listNormalRecords()); }

    @GetMapping("/normal-records/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NormalRecord> getNormalRecord(@PathVariable String id) {
        return records.getNormalRecord(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/normal-records")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<NormalRecord> createNormalRecord(@RequestBody NormalRecord record) {
        return ResponseEntity.ok(records.createNormalRecord(record));
    }

    @PutMapping("/normal-records/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<NormalRecord> updateNormalRecord(@PathVariable String id, @RequestBody NormalRecord record) {
        return ResponseEntity.ok(records.updateNormalRecord(id, record));
    }

    @PatchMapping("/normal-records/{id}/status")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> updateNormalStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        if (!records.updateNormalStatus(id, body.get("status"))) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of("status", "updated"));
    }

    @DeleteMapping("/normal-records/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> deleteNormalRecord(@PathVariable String id) {
        records.deleteNormalRecord(id);
        return ResponseEntity.ok(Map.of("status", "deleted"));
    }

    @PostMapping("/sync/normal-records")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> syncNormalRecords(@RequestBody List<NormalRecord> values) {
        return ResponseEntity.ok(Map.of("synced", records.syncNormalRecords(values)));
    }

    @GetMapping("/critical-records/list")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CriticalRecord>> listCriticalRecords() { return ResponseEntity.ok(records.listCriticalRecords()); }

    @GetMapping("/critical-records/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CriticalRecord> getCriticalRecord(@PathVariable String id) {
        return records.getCriticalRecord(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/critical-records")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<CriticalRecord> createCriticalRecord(@RequestBody CriticalRecord record) {
        return ResponseEntity.ok(records.createCriticalRecord(record));
    }

    @PutMapping("/critical-records/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<CriticalRecord> updateCriticalRecord(@PathVariable String id, @RequestBody CriticalRecord record) {
        return ResponseEntity.ok(records.updateCriticalRecord(id, record));
    }

    @PatchMapping("/critical-records/{id}/status")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> updateCriticalStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        if (!records.updateCriticalStatus(id, body.get("status"))) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of("status", "updated"));
    }

    @DeleteMapping("/critical-records/{id}")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> deleteCriticalRecord(@PathVariable String id) {
        records.deleteCriticalRecord(id);
        return ResponseEntity.ok(Map.of("status", "deleted"));
    }

    @PostMapping("/sync/critical-records")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<?> syncCriticalRecords(@RequestBody List<CriticalRecord> values) {
        return ResponseEntity.ok(Map.of("synced", records.syncCriticalRecords(values)));
    }
}
