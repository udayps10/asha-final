package com.aasha.web.controller;

import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import com.aasha.web.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

class AuthControllerTest {
    UserRepository users = mock(UserRepository.class);
    JwtService jwt = mock(JwtService.class);
    PasswordEncoder passwords = mock(PasswordEncoder.class);
    MockMvc mvc;
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(users, jwt, passwords)).build();
    }
    private AppUser user() {
        AppUser u = new AppUser(); u.setUid("test-id"); u.setEmail("test@example.test");
        u.setName("Test"); u.setPasswordHash("hash"); return u;
    }
    private final String login = "{\"email\":\"test@example.test\",\"password\":\"password\"}";
    @Test void unknownAccountReturnsSameJsonError() throws Exception {
        mvc.perform(post("/api/auth/login").accept(APPLICATION_JSON).contentType(APPLICATION_JSON).content(login))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("Invalid email or password"));
        verifyNoInteractions(jwt);
    }
    @Test void wrongPasswordReturnsSameJsonError() throws Exception {
        when(users.findByEmail("test@example.test")).thenReturn(Optional.of(user()));
        mvc.perform(post("/api/auth/login").accept(APPLICATION_JSON).contentType(APPLICATION_JSON).content(login))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("Invalid email or password"));
        verifyNoInteractions(jwt);
    }
    @Test void pendingOfficialCannotLogin() throws Exception {
        AppUser u=user(); u.setRole("official"); u.setApproved(false);
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        when(passwords.matches("password", "hash")).thenReturn(true);
        mvc.perform(post("/api/auth/login").accept(APPLICATION_JSON).contentType(APPLICATION_JSON).content(login))
            .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("Account pending approval"));
        verifyNoInteractions(jwt);
    }
    @Test void validLoginStillIssuesToken() throws Exception {
        when(users.findByEmail("test@example.test")).thenReturn(Optional.of(user()));
        when(passwords.matches("password", "hash")).thenReturn(true);
        when(jwt.generateToken("test-id", "test@example.test", "user", 0)).thenReturn("test-token");
        mvc.perform(post("/api/auth/login").accept(APPLICATION_JSON).contentType(APPLICATION_JSON).content(login))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").value("test-token"));
    }
    @Test void missingProfileReturnsNotFound() throws Exception {
        when(jwt.getUid("test-token")).thenReturn("deleted-user");
        mvc.perform(get("/api/auth/profile").accept(APPLICATION_JSON).header("Authorization", "Bearer test-token"))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("User not found"));
    }
    @Test void duplicateRegistrationStillReturnsBadRequest() throws Exception {
        when(users.existsByEmail("test@example.test")).thenReturn(true);
        mvc.perform(post("/api/auth/register").accept(APPLICATION_JSON).contentType(APPLICATION_JSON).content(login))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Email already registered"));
        verify(users, never()).save(any());
    }
}
