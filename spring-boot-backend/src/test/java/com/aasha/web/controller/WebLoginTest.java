package com.aasha.web.controller;

import com.aasha.web.config.SecurityConfig;
import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import com.aasha.web.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WebAuthController.class)
@Import(SecurityConfig.class)
class WebLoginTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockBean UserRepository users;
    @MockBean JwtService jwt;

    @Test void visitorIsSentToLogin() throws Exception {
        for (String page : new String[]{"/", "/search", "/critical", "/camps"})
            mvc.perform(get(page)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
    }
    @Test void emailLoginWorksWithExistingAccount() throws Exception {
        AppUser user = new AppUser(); user.setEmail("citizen@example.test");
        user.setPasswordHash(encoder.encode("test-password"));
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        mvc.perform(post("/login").with(csrf()).param("email", user.getEmail()).param("password", "test-password"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/"));
    }
    @Test void registrationCannotGrantOfficialRole() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("name", "Test").param("email", "test@example.test")
            .param("phone", "1234567890").param("password", "test-password").param("role", "official"))
            .andExpect(redirectedUrl("/login?registered"));
        verify(users).save(argThat(user -> "user".equals(user.getRole())));
    }
}
