package com.aasha.web.controller;

import com.aasha.web.dto.IncidentResponse;
import com.aasha.web.entity.Incident;
import com.aasha.web.service.IncidentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {
    private final IncidentService service;

    public IncidentController(IncidentService service) { this.service = service; }

    @GetMapping({"", "/active"})
    public ResponseEntity<List<IncidentResponse>> active() {
        return ResponseEntity.ok(service.activeSearchable());
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getById(@PathVariable String id) {
        Incident incident = service.requireExisting(id);
        return ResponseEntity.ok(IncidentResponse.from(incident));
    }

    @GetMapping("/all")
    @PreAuthorize("@headOfficialAuthorization.isHeadOfficial(authentication)")
    public ResponseEntity<List<IncidentResponse>> allIncidents() {
        return ResponseEntity.ok(service.allIncidents());
    }

    @PostMapping
    @PreAuthorize("@headOfficialAuthorization.isHeadOfficial(authentication)")
    public ResponseEntity<IncidentResponse> create(@RequestBody Incident request, Authentication authentication) {
        return ResponseEntity.status(201).body(service.createIncident(request, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@headOfficialAuthorization.isHeadOfficial(authentication)")
    public ResponseEntity<IncidentResponse> update(@PathVariable String id, @RequestBody Incident request) {
        return ResponseEntity.ok(service.updateIncident(id, request));
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("@headOfficialAuthorization.isHeadOfficial(authentication)")
    public ResponseEntity<IncidentResponse> setActive(@PathVariable String id, @RequestBody Map<String, Object> body) {
        if (!(body.get("active") instanceof Boolean active))
            throw new IllegalArgumentException("active must be true or false");
        return ResponseEntity.ok(service.setActive(id, active));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalidRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> missingIncident(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("error", exception.getReason()));
    }
}
