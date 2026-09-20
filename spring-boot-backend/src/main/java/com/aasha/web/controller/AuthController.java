package com.aasha.web.controller;

import com.aasha.web.dto.AuthRequest;
import com.aasha.web.dto.AuthResponse;
import com.aasha.web.entity.AppUser;
import com.aasha.web.repository.UserRepository;
import com.aasha.web.service.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepo;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepo, JwtService jwtService, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest request) {
        if (userRepo.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already registered");
        }

        AppUser user = new AppUser();
        user.setUid(UUID.randomUUID().toString());
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole("user");
        user.setApproved(true);
        userRepo.save(user);

        String token = jwtService.generateToken(user.getUid(), user.getEmail(), user.getRole(), user.getAccessVersion());
        return ResponseEntity.ok(new AuthResponse(token, user.getUid(), user.getName(), user.getEmail(), user.getRole(), user.getApproved()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        AppUser user = userRepo.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (!user.isEnabled()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account disabled");

        if ("official".equals(user.getRole()) && !Boolean.TRUE.equals(user.getApproved())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account pending approval");
        }

        String token = jwtService.generateToken(user.getUid(), user.getEmail(), user.getRole(), user.getAccessVersion());
        return ResponseEntity.ok(new AuthResponse(token, user.getUid(), user.getName(), user.getEmail(), user.getRole(), user.getApproved()));
    }

    @GetMapping("/profile")
    public ResponseEntity<?> profile(@RequestHeader("Authorization") String authHeader) {
        String uid = extractUid(authHeader);
        if (uid == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");

        AppUser user = userRepo.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return ResponseEntity.ok(Map.of(
            "uid", user.getUid(),
            "name", user.getName(),
            "email", user.getEmail(),
            "role", user.getRole(),
            "approved", user.getApproved(),
            "organization", user.getOrganization() != null ? user.getOrganization() : ""
        ));
    }

    // Preserve the JSON error contract used by the mobile app.
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleAuthError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("error", exception.getReason() != null ? exception.getReason() : "Request failed"));
    }

    private String extractUid(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            return jwtService.getUid(authHeader.substring(7));
        } catch (Exception e) {
            return null;
        }
    }
}
