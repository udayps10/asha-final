package com.aasha.web.service;
import java.util.ArrayList;
import com.aasha.web.dto.AlertRequest;
import com.aasha.web.dto.IncidentResponse;
import com.aasha.web.entity.Incident;
import com.aasha.web.repository.IncidentRepository;
import com.aasha.web.util.SeverityZoneConfig;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncidentService {
    private final IncidentRepository repository;

    public IncidentService(IncidentRepository repository) { this.repository = repository; }

    public List<IncidentResponse> activeSearchable() {
        return repository.findByActiveTrueAndSearchableTrueOrderByCreatedAtDesc()
                .stream().map(IncidentResponse::from).toList();
    }

    public Incident requireActiveSearchable(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("incident_id is required");
        return repository.findById(id.trim())
                .filter(value -> value.isActive() && value.isSearchable())
                .orElseThrow(() -> new IllegalArgumentException("incident_id is not active or searchable"));
    }

    public Incident createFromAlert(AlertRequest request, String creator) {
        Incident incident = new Incident();
        incident.setId(UUID.randomUUID().toString());
        incident.setName(request.getTitle().trim());
        incident.setDescription(request.getMessage());
        incident.setActive(true);
        incident.setSearchable(true);
        incident.setDistrict(request.getDistrict());
        incident.setState(request.getState());
        incident.setLatitude(request.getLatitude());
        incident.setLongitude(request.getLongitude());
        var zoneRadii = SeverityZoneConfig.getZoneRadii(request.getSeverity());
        incident.setRadiusKm(zoneRadii.greenKm());
        incident.setSeverity(request.getSeverity());
        incident.setCreatedBy(creator);
        return repository.save(incident);
    }
    public List<IncidentResponse> allIncidents() {
        List<IncidentResponse> result = new ArrayList<>();

        for (Incident incident : repository.findAll()) {
            result.add(IncidentResponse.from(incident));
        }

        return result;
    }

    public Incident requireExisting(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("incident_id is required");
        return repository.findById(id.trim())
                .orElseThrow(() -> new IllegalArgumentException("Unknown incident_id"));
    }

    @Transactional
    public IncidentResponse createIncident(Incident request, String creator) {
        validateIncident(request);
        Incident incident = new Incident();
        incident.setId(UUID.randomUUID().toString());
        copyDetails(request, incident);
        incident.setCreatedBy(creator);
        incident.setActive(true);
        incident.setSearchable(true);
        return IncidentResponse.from(repository.save(incident));
    }

    @Transactional
    public IncidentResponse updateIncident(String id, Incident request) {
        validateIncident(request);
        Incident incident = findForManagement(id);
        copyDetails(request, incident);
        return IncidentResponse.from(repository.save(incident));
    }

    @Transactional
    public IncidentResponse setActive(String id, boolean active) {
        Incident incident = findForManagement(id);
        incident.setActive(active);
        incident.setSearchable(active);
        return IncidentResponse.from(repository.save(incident));
    }

    private Incident findForManagement(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found"));
    }

    // Copy only editable fields: clients cannot overwrite IDs, ownership or timestamps.
    private void copyDetails(Incident request, Incident incident) {
        incident.setName(request.getName().trim());
        incident.setDescription(request.getDescription());
        incident.setDistrict(request.getDistrict());
        incident.setState(request.getState());
        incident.setLatitude(request.getLatitude());
        incident.setLongitude(request.getLongitude());
        String severity = request.getSeverity().trim().toUpperCase(Locale.ROOT);
        incident.setSeverity(severity);
        incident.setRadiusKm(SeverityZoneConfig.getGreenKm(severity));
    }

    private void validateIncident(Incident request) {
        if (request.getName() == null || request.getName().isBlank() || request.getName().trim().length() > 255)
            throw new IllegalArgumentException("Name must contain 1 to 255 characters");
        if (request.getSeverity() == null || !Set.of("MODERATE", "SEVERE", "CRITICAL")
                .contains(request.getSeverity().trim().toUpperCase(Locale.ROOT)))
            throw new IllegalArgumentException("Severity must be MODERATE, SEVERE or CRITICAL");
        if ((request.getDistrict() != null && request.getDistrict().length() > 255)
                || (request.getState() != null && request.getState().length() > 255))
            throw new IllegalArgumentException("District and state must not exceed 255 characters");
        Double lat = request.getLatitude();
        Double lng = request.getLongitude();
        if (lat == null && lng == null) return;
        if (lat == null || lng == null || !Double.isFinite(lat) || !Double.isFinite(lng)
                || lat < -90 || lat > 90 || lng < -180 || lng > 180)
            throw new IllegalArgumentException("Provide valid latitude and longitude together");
    }
}
