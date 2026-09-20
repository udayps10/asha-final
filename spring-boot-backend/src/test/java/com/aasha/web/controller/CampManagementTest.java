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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ApiController.class, PublicController.class})
@Import({SecurityConfig.class, CampManagementService.class, RecordManagementService.class})
class CampManagementTest {
    @Autowired MockMvc mvc;
    @MockBean ActivityLogService activity;
    @MockBean CampRepository camps;
    @MockBean NormalRecordRepository normalRecords;
    @MockBean CriticalRecordRepository criticalRecords;
    @MockBean NotificationService notifications;
    @MockBean IncidentService incidents;
    @MockBean RecordService records;
    @MockBean JwtService jwtService;
    @MockBean UserRepository users;

    private Camp camp() {
        Camp c = new Camp(); c.setId("camp-a"); c.setName("Camp A");
        c.setMaximumCapacity(100); c.setCurrentOccupancy(78); return c;
    }

    @Test void publicListsNeverExposeCapacity() throws Exception {
        when(records.getActiveCamps()).thenReturn(List.of(camp()));
        when(camps.findByActiveTrue()).thenReturn(List.of(camp()));
        for (String url : List.of("/api/camps", "/api/camps/list/active")) {
            mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Camp A"))
                .andExpect(jsonPath("$[0].maximumCapacity").doesNotExist())
                .andExpect(jsonPath("$[0].currentOccupancy").doesNotExist());
        }
    }

    @Test void anonymousCannotManageCamps() throws Exception {
        mvc.perform(get("/api/camps/list")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/camps").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test @WithMockUser(roles="USER") void citizenCannotReadPrivateListOrWrite() throws Exception {
        mvc.perform(get("/api/camps/list")).andExpect(status().isForbidden());
        mvc.perform(put("/api/camps/camp-a").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/sync/camps").contentType(MediaType.APPLICATION_JSON).content("[]"))
            .andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles="OFFICIAL") void officialSeesInactiveCampAndOccupancy() throws Exception {
        Camp c = camp(); c.setActive(false);
        when(camps.findAll()).thenReturn(List.of(c));
        mvc.perform(get("/api/camps/list")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].currentOccupancy").value(78))
            .andExpect(jsonPath("$[0].active").value(false));
    }

    @Test @WithMockUser(roles="OFFICIAL") void invalidHeadcountsAreRejected() throws Exception {
        for (String json : List.of("{\"maximumCapacity\":100,\"currentOccupancy\":101}",
                "{\"maximumCapacity\":100,\"currentOccupancy\":-1}", "{\"maximumCapacity\":100}")) {
            mvc.perform(post("/api/camps").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        }
        verify(camps, never()).save(any());
    }

    @Test @WithMockUser(roles="OFFICIAL") void officialCanSaveCapacityAndDeactivate() throws Exception {
        when(camps.save(any())).thenAnswer(inv -> inv.getArgument(0));
        mvc.perform(put("/api/camps/camp-a").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Camp A\",\"active\":false,\"maximumCapacity\":100,\"currentOccupancy\":78}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false))
            .andExpect(jsonPath("$.maximumCapacity").value(100))
            .andExpect(jsonPath("$.currentOccupancy").value(78));
    }

    @Test @WithMockUser(roles="OFFICIAL") void olderClientDoesNotEraseCapacity() throws Exception {
        when(camps.findById("camp-a")).thenReturn(Optional.of(camp()));
        when(camps.save(any())).thenAnswer(inv -> inv.getArgument(0));
        mvc.perform(put("/api/camps/camp-a").contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Updated\",\"active\":true}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.maximumCapacity").value(100))
            .andExpect(jsonPath("$.currentOccupancy").value(78));
    }

    @Test void anonymousCannotReadOrChangeRecords() throws Exception {
        for (String type : List.of("normal-records", "critical-records")) {
            mvc.perform(get("/api/" + type + "/list")).andExpect(status().isUnauthorized());
            mvc.perform(put("/api/" + type + "/test").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
            mvc.perform(delete("/api/" + type + "/test")).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(normalRecords, criticalRecords);
    }

    @Test @WithMockUser(roles="USER") void citizenCanReadButCannotModifyRecords() throws Exception {
        for (String type : List.of("normal-records", "critical-records")) {
            mvc.perform(get("/api/" + type + "/list")).andExpect(status().isOk());
            mvc.perform(put("/api/" + type + "/test").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
            mvc.perform(post("/api/sync/" + type).contentType(MediaType.APPLICATION_JSON).content("[]"))
                .andExpect(status().isForbidden());
        }
    }

    @Test @WithMockUser(roles="OFFICIAL") void bulkCampSyncPreservesLegacyCapacityAndOfflineIds() throws Exception {
        when(camps.save(any())).thenAnswer(i -> i.getArgument(0));
        when(camps.findById("camp-a")).thenReturn(Optional.of(camp()));
        mvc.perform(post("/api/sync/camps").contentType(MediaType.APPLICATION_JSON)
            .content("[{\"id\":\"camp-a\",\"name\":\"Updated\"},{\"name\":\"New\",\"maximumCapacity\":10,\"currentOccupancy\":3}]"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.synced").value(2));
        verify(camps).save(argThat(c -> "camp-a".equals(c.getId()) && Integer.valueOf(100).equals(c.getMaximumCapacity())));
        verify(camps).save(argThat(c -> "New".equals(c.getName()) && c.getId() != null));
    }

    @Test @WithMockUser(roles="OFFICIAL") void deletionKeepsRequestedTextResponse() throws Exception {
        mvc.perform(delete("/api/camps/camp-a")).andExpect(status().isOk())
            .andExpect(content().string("Camp deleted successfully"));
        verify(camps).deleteById("camp-a");
    }
}
