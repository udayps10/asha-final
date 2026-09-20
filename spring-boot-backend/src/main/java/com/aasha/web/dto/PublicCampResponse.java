package com.aasha.web.dto;

import com.aasha.web.entity.Camp;
import java.time.LocalDateTime;

/** Public camp information deliberately excludes officials' occupancy figures. */
public record PublicCampResponse(
        String id, String name, String locationName, String address,
        Double latitude, Double longitude, Double locationAccuracy,
        String contactNumber, String officerName, String officerUid,
        Boolean active, LocalDateTime createdAt, LocalDateTime updatedAt) {
    public static PublicCampResponse from(Camp c) {
        return new PublicCampResponse(c.getId(), c.getName(), c.getLocationName(), c.getAddress(),
                c.getLatitude(), c.getLongitude(), c.getLocationAccuracy(), c.getContactNumber(),
                c.getOfficerName(), c.getOfficerUid(), c.getActive(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
