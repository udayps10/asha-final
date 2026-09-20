package com.aasha.web.controller;

import com.aasha.web.config.SecurityConfig;
import com.aasha.web.entity.Incident;
import com.aasha.web.repository.*;
import com.aasha.web.security.HeadOfficialAuthorization;
import com.aasha.web.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@WebMvcTest(value=IncidentController.class, properties="head-official.email=head@example.test")
@Import({SecurityConfig.class, HeadOfficialAuthorization.class, IncidentService.class})
class IncidentManagementTest {
    @Autowired MockMvc mvc;
    @MockBean ActivityLogService activity;
    @MockBean IncidentRepository incidents;
    @MockBean UserRepository users;
    @MockBean JwtService jwt;
    private final String valid = "{\"name\":\"Flood\",\"severity\":\"SEVERE\",\"latitude\":25,\"longitude\":85}";

    @Test void loggedOutCannotManage() throws Exception {
        mvc.perform(get("/api/incidents/all")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/incidents").contentType(APPLICATION_JSON).content(valid)).andExpect(status().isUnauthorized());
    }
    @Test @WithMockUser(username="officer@example.test", roles="OFFICIAL") void ordinaryOfficerCannotManage() throws Exception {
        mvc.perform(get("/api/incidents/all")).andExpect(status().isForbidden());
        mvc.perform(post("/api/incidents").contentType(APPLICATION_JSON).content(valid)).andExpect(status().isForbidden());
        mvc.perform(put("/api/incidents/i").contentType(APPLICATION_JSON).content(valid)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/incidents/i/active").contentType(APPLICATION_JSON).content("{\"active\":false}"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(incidents);
    }
    @Test @WithMockUser(roles="USER") void citizenStillGetsActiveIncidents() throws Exception {
        when(incidents.findByActiveTrueAndSearchableTrueOrderByCreatedAtDesc()).thenReturn(List.of());
        mvc.perform(get("/api/incidents/active")).andExpect(status().isOk());
        mvc.perform(get("/api/incidents/all")).andExpect(status().isForbidden());
    }
    @Test @WithMockUser(username="head@example.test", roles="OFFICIAL") void headCreatesWithCalculatedZoneRadii() throws Exception {
        when(incidents.save(any())).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/api/incidents").contentType(APPLICATION_JSON).content(valid))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.redZoneKm").value(2)).andExpect(jsonPath("$.greenZoneKm").value(10));
        verify(incidents).save(argThat(i -> "head@example.test".equals(i.getCreatedBy()) && i.isActive() && i.isSearchable()));
    }
    @Test @WithMockUser(username="head@example.test", roles="OFFICIAL") void editPreservesOwnershipAndClosedStatus() throws Exception {
        Incident old = new Incident(); old.setId("i"); old.setCreatedBy("original"); old.setActive(false); old.setSearchable(false);
        when(incidents.findById("i")).thenReturn(Optional.of(old));
        when(incidents.save(any())).thenAnswer(i -> i.getArgument(0));
        mvc.perform(put("/api/incidents/i").contentType(APPLICATION_JSON).content(valid))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("i"))
            .andExpect(jsonPath("$.active").value(false));
        verify(incidents).save(argThat(i -> "original".equals(i.getCreatedBy())));
    }
    @Test @WithMockUser(username="head@example.test", roles="OFFICIAL") void headCanCloseAndReactivate() throws Exception {
        Incident old = new Incident(); old.setId("i");
        when(incidents.findById("i")).thenReturn(Optional.of(old));
        when(incidents.save(any())).thenAnswer(i -> i.getArgument(0));
        for (boolean active : new boolean[]{false, true}) {
            mvc.perform(patch("/api/incidents/i/active").contentType(APPLICATION_JSON).content("{\"active\":" + active + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(active))
                .andExpect(jsonPath("$.searchable").value(active));
        }
        verify(incidents, never()).delete(any());
    }
    @Test @WithMockUser(username="head@example.test", roles="OFFICIAL") void invalidInputsAndMissingIncidentAreRejected() throws Exception {
        for (String json : List.of("{}", "{\"name\":\"Flood\",\"severity\":\"WRONG\"}",
                "{\"name\":\"Flood\",\"severity\":\"SEVERE\",\"latitude\":91,\"longitude\":85}")) {
            mvc.perform(post("/api/incidents").contentType(APPLICATION_JSON).content(json)).andExpect(status().isBadRequest());
        }
        mvc.perform(patch("/api/incidents/missing/active").contentType(APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/incidents/missing").contentType(APPLICATION_JSON).content(valid)).andExpect(status().isNotFound());
        verify(incidents, never()).save(any());
    }
    @Test @WithMockUser(username="head@example.test", roles="OFFICIAL") void headListIncludesClosedIncidents() throws Exception {
        Incident closed = new Incident(); closed.setId("closed"); closed.setActive(false);
        when(incidents.findAll()).thenReturn(List.of(closed));
        mvc.perform(get("/api/incidents/all")).andExpect(status().isOk()).andExpect(jsonPath("$[0].active").value(false));
    }
}
