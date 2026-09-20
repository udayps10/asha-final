package com.aasha.web.controller;

import com.aasha.web.config.SecurityConfig;
import com.aasha.web.entity.Camp;
import com.aasha.web.repository.*;
import com.aasha.web.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OfficialDashboardController.class)
@Import({SecurityConfig.class, OfficialDashboardService.class})
class OfficialDashboardTest {
    @Autowired MockMvc mvc;
    @MockBean CampRepository camps;
    @MockBean NormalRecordRepository normal;
    @MockBean CriticalRecordRepository critical;
    @MockBean UserSosRepository sos;
    @MockBean AlertRepository alerts;
    @MockBean UserRepository users;
    @MockBean JwtService jwt;

    @Test void anonymousCannotAccess() throws Exception {
        mvc.perform(get("/api/official/dashboard")).andExpect(status().isUnauthorized());
        verifyNoInteractions(camps, normal, critical, sos, alerts);
    }
    @Test @WithMockUser(roles="USER") void citizensCannotAccess() throws Exception {
        mvc.perform(get("/api/official/dashboard")).andExpect(status().isForbidden());
        verifyNoInteractions(camps, normal, critical, sos, alerts);
    }
    @Test @WithMockUser(roles="OFFICIAL") void emptyDatabaseProducesZeroTotals() throws Exception {
        mvc.perform(get("/api/official/dashboard")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalCamps").value(0))
            .andExpect(jsonPath("$.availableSpaces").value(0));
    }
    @Test @WithMockUser(roles="OFFICIAL") void totalsExcludeInactiveAndUnknownCapacity() throws Exception {
        Camp known = new Camp(); known.setMaximumCapacity(100); known.setCurrentOccupancy(70);
        Camp unknown = new Camp();
        when(camps.count()).thenReturn(3L);
        when(camps.findByActiveTrue()).thenReturn(List.of(known, unknown));
        when(normal.count()).thenReturn(12L); when(critical.count()).thenReturn(4L);
        when(sos.count()).thenReturn(5L); when(sos.countByStatus("RECEIVED")).thenReturn(2L);
        mvc.perform(get("/api/official/dashboard")).andExpect(status().isOk())
            .andExpect(jsonPath("$.activeCamps").value(2))
            .andExpect(jsonPath("$.inactiveCamps").value(1))
            .andExpect(jsonPath("$.totalCapacity").value(100))
            .andExpect(jsonPath("$.totalOccupancy").value(70))
            .andExpect(jsonPath("$.availableSpaces").value(30))
            .andExpect(jsonPath("$.campsMissingCapacity").value(1))
            .andExpect(jsonPath("$.totalNormalRecords").value(12))
            .andExpect(jsonPath("$.totalCriticalRecords").value(4))
            .andExpect(jsonPath("$.newSos").value(2));
    }
}
