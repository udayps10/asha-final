package com.aasha.web.service;

import com.aasha.web.entity.Camp;
import com.aasha.web.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OfficialDashboardService {

    @Autowired
    private CampRepository campRepository;

    @Autowired
    private NormalRecordRepository normalRecordRepository;

    @Autowired
    private CriticalRecordRepository criticalRecordRepository;

    @Autowired
    private UserSosRepository sosRepository;

    @Autowired
    private AlertRepository alertRepository;

    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new HashMap<>();

        // Camps
        long totalCamps = campRepository.count();
        List<Camp> activeCamps = campRepository.findByActiveTrue();

        summary.put("totalCamps", totalCamps);
        summary.put("activeCamps", activeCamps.size());
        summary.put("inactiveCamps", totalCamps - activeCamps.size());

        // Capacity of active camps
        long capacity = 0;
        long occupied = 0;
        long missingCapacity = 0;

        for (Camp camp : activeCamps) {
            if (camp.getMaximumCapacity() == null
                    || camp.getCurrentOccupancy() == null) {
                missingCapacity++;
                continue;
            }

            capacity += camp.getMaximumCapacity();
            occupied += camp.getCurrentOccupancy();
        }

        summary.put("totalCapacity", capacity);
        summary.put("totalOccupancy", occupied);
        summary.put("availableSpaces", capacity - occupied);
        summary.put("campsMissingCapacity", missingCapacity);

        // Records
        summary.put("totalNormalRecords", normalRecordRepository.count());
        summary.put("totalCriticalRecords", criticalRecordRepository.count());

        // SOS requests
        summary.put("totalSos", sosRepository.count());
        summary.put("newSos", sosRepository.countByStatus("RECEIVED"));
        summary.put("acknowledgedSos", sosRepository.countByStatus("ACKNOWLEDGED"));
        summary.put("resolvedSos", sosRepository.countByStatus("RESOLVED"));
        summary.put("cancelledSos", sosRepository.countByStatus("CANCELLED"));

        // Alerts
        summary.put("activeAlerts",
                alertRepository.findByActiveTrueOrderByCreatedAtDesc().size());

        return summary;
    }
}