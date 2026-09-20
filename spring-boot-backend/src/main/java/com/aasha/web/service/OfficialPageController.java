package com.aasha.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class OfficialPageController {

    @GetMapping("/official/camps")
    @PreAuthorize("hasRole('OFFICIAL')")
    public String campMap() {
        return "official/camps";
    }
}