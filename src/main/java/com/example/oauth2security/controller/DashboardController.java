package com.example.oauth2security.controller;

import com.example.oauth2security.model.SecureToken;
import com.example.oauth2security.security.service.TokenBindingService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Dashboard controller for authenticated users
 */
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final TokenBindingService tokenBindingService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal OAuth2User principal,
            HttpSession session,
            Model model) {

        // Get user information
        String name = principal.getAttribute("name");
        String email = principal.getAttribute("email");

        // Get secure token information
        SecureToken token = tokenBindingService.getTokenBySession(session);

        model.addAttribute("userName", name);
        model.addAttribute("userEmail", email);
        model.addAttribute("sessionId", session.getId());
        model.addAttribute("csrfToken", session.getAttribute("CSRF_TOKEN"));

        if (token != null) {
            model.addAttribute("tokenId", token.getTokenId());
            model.addAttribute("provider", token.getProvider());
            model.addAttribute("createdAt", token.getCreatedAt());
            model.addAttribute("expiresAt", token.getExpiresAt());
            model.addAttribute("usageCount", token.getUsageCount());
            model.addAttribute("deviceInfo", token.getDeviceMetadata());
        }

        return "dashboard";
    }
}
