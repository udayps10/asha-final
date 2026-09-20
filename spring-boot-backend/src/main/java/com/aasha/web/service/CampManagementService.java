package com.aasha.web.service;

import java.util.UUID;
import java.util.List;
import com.aasha.web.dto.PublicCampResponse;
import org.springframework.transaction.annotation.Transactional;
import com.aasha.web.entity.Camp;
import com.aasha.web.repository.CampRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@org.springframework.transaction.annotation.Transactional
public class CampManagementService {
    @org.springframework.beans.factory.annotation.Autowired
    private ActivityLogService activity;
    private final CampRepository campRepository;

    public CampManagementService(CampRepository campRepository) {
        this.campRepository = campRepository;
    }

    public List<Camp> listCamps() {
        return campRepository.findAll();
    }

    public List<PublicCampResponse> listActiveCamps() {
        return campRepository.findByActiveTrue().stream().map(PublicCampResponse::from).toList();
    }

    @Transactional
    public int syncCamps(List<Camp> camps) {
        for (Camp camp : camps) {
            String id = camp.getId();
            if (id == null || id.isEmpty()) id = UUID.randomUUID().toString();
            updateCamp(id, camp);
        }
        return camps.size();
    }

    public Camp createCamp(Camp camp) {
        camp.setId(UUID.randomUUID().toString());
        validateCampCapacity(camp);
        Camp saved = campRepository.save(camp);
        activity.record("SAVE_CAMP", "CAMP", saved.getId());
        return saved;
    }

    public Camp updateCamp(String id, Camp camp) {
        camp.setId(id);
        campRepository.findById(id).ifPresent(existing -> {
            if (camp.getMaximumCapacity() == null && camp.getCurrentOccupancy() == null) {
                camp.setMaximumCapacity(existing.getMaximumCapacity());
                camp.setCurrentOccupancy(existing.getCurrentOccupancy());
            }
            camp.setCreatedAt(existing.getCreatedAt());
        });
        validateCampCapacity(camp);
        Camp saved = campRepository.save(camp);
        activity.record("SAVE_CAMP", "CAMP", saved.getId());
        return saved;
    }

    public void deleteCamp(String id) {
        campRepository.deleteById(id);
        activity.record("DELETE_CAMP", "CAMP", id);
    }

    private void validateCampCapacity(Camp camp) {
        Integer capacity = camp.getMaximumCapacity();
        Integer occupancy = camp.getCurrentOccupancy();
        if (capacity == null && occupancy == null) return;
        if (capacity == null || occupancy == null || capacity < 0 || occupancy < 0 || occupancy > capacity) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Capacity and occupancy must be nonnegative; occupancy cannot exceed capacity.");
        }
    }
}
