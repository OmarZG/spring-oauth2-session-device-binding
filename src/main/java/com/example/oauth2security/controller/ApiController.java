package com.example.oauth2security.controller;

import com.example.oauth2security.model.SecureToken;
import com.example.oauth2security.security.service.DeviceMetadataService;
import com.example.oauth2security.security.service.TokenBindingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST API endpoints for testing security features
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final TokenBindingService tokenBindingService;
    private final DeviceMetadataService deviceMetadataService;

    /**
     * Get current user profile
     */
    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(
            @AuthenticationPrincipal OAuth2User principal,
            HttpSession session) {

        Map<String, Object> profile = new HashMap<>();
        profile.put("name", principal.getAttribute("name"));
        profile.put("email", principal.getAttribute("email"));
        profile.put("sessionId", session.getId());

        SecureToken token = tokenBindingService.getTokenBySession(session);
        if (token != null) {
            profile.put("tokenId", token.getTokenId());
            profile.put("provider", token.getProvider());
            profile.put("tokenValid", token.isValid());
        }

        return ResponseEntity.ok(profile);
    }

    /**
     * Get security information
     */
    @GetMapping("/security-info")
    public ResponseEntity<Map<String, Object>> getSecurityInfo(
            HttpServletRequest request,
            HttpSession session) {

        Map<String, Object> info = new HashMap<>();

        // Session info
        info.put("sessionId", session.getId());
        info.put("csrfToken", session.getAttribute("CSRF_TOKEN"));

        // Device info
        info.put("currentDevice", deviceMetadataService.extractMetadata(request));

        // Token info
        SecureToken token = tokenBindingService.getTokenBySession(session);
        if (token != null) {
            Map<String, Object> tokenInfo = new HashMap<>();
            tokenInfo.put("tokenId", token.getTokenId());
            tokenInfo.put("createdAt", token.getCreatedAt());
            tokenInfo.put("expiresAt", token.getExpiresAt());
            tokenInfo.put("usageCount", token.getUsageCount());
            tokenInfo.put("valid", token.isValid());
            tokenInfo.put("registeredDevice", token.getDeviceMetadata());

            info.put("token", tokenInfo);

            // Calculate device similarity
            int similarity = deviceMetadataService.calculateSimilarity(
                    request, token.getDeviceMetadata());
            info.put("deviceSimilarity", similarity + "%");
        }

        return ResponseEntity.ok(info);
    }

    /**
     * Test endpoint for CSRF protection
     */
    @PostMapping("/test-csrf")
    public ResponseEntity<Map<String, String>> testCsrf() {
        Map<String, String> response = new HashMap<>();
        response.put("message", "CSRF validation passed!");
        response.put("timestamp", String.valueOf(System.currentTimeMillis()));
        return ResponseEntity.ok(response);
    }

    /**
     * Revoke current token
     */
    @PostMapping("/revoke-token")
    public ResponseEntity<Map<String, String>> revokeToken(HttpSession session) {
        SecureToken token = tokenBindingService.getTokenBySession(session);

        if (token != null) {
            tokenBindingService.revokeToken(token.getTokenId(), "User requested revocation");

            Map<String, String> response = new HashMap<>();
            response.put("message", "Token revoked successfully");
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.badRequest().body(
                Map.of("error", "No active token found"));
    }
}
