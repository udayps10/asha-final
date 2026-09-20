package com.aasha.web.service;

import java.util.UUID;
import com.aasha.web.entity.Camp;
import com.aasha.web.repository.CampRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CampManagementService {
    private final CampRepository campRepository;

    public CampManagementService(CampRepository campRepository) {
        this.campRepository = campRepository;
    }

    public Camp createCamp(Camp camp) {
        camp.setId(UUID.randomUUID().toString());
        validateCampCapacity(camp);
        return campRepository.save(camp);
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
        return campRepository.save(camp);
    }

    public void deleteCamp(String id) {
        campRepository.deleteById(id);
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
