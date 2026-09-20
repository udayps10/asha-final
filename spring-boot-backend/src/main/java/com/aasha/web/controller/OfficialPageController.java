package com.aasha.web.controller;

import com.aasha.web.security.HeadOfficialAuthorization;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class OfficialPageController {
    @Autowired
    private HeadOfficialAuthorization headOfficialAuthorization;

    @GetMapping({"/official", "/official/dashboard", "/official/camps"})
    @PreAuthorize("hasRole('OFFICIAL')")
    public String portal(Authentication authentication, Model model) {
        model.addAttribute("headOfficial", headOfficialAuthorization.isHeadOfficial(authentication));
        model.addAttribute("account", authentication.getName());
        return "official/portal";
    }
}
