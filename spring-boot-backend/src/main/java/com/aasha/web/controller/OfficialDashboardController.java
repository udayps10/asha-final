package com.aasha.web.controller;

import com.aasha.web.service.OfficialDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/official")
public class OfficialDashboardController {
    @Autowired
    private OfficialDashboardService dashboardService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('OFFICIAL')")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }
}
