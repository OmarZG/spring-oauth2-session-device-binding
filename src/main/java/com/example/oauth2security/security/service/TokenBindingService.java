package com.example.oauth2security.security.service;

import com.example.oauth2security.model.DeviceMetadata;
import com.example.oauth2security.model.SecureToken;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for binding OAuth2 tokens to sessions and devices
 * Prevents token theft and hijacking
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBindingService {

    private final DeviceMetadataService deviceMetadataService;

    // In-memory storage (use Redis in production)
    private final Map<String, SecureToken> tokenStore = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToTokenMap = new ConcurrentHashMap<>();

    /**
     * Create and bind a new token to session and device
     */
    public SecureToken createBoundToken(String accessToken,
            String refreshToken,
            String userId,
            String provider,
            HttpServletRequest request,
            long expirationMillis) {
        HttpSession session = request.getSession(true);
        String sessionId = session.getId();

        // Extract device metadata
        DeviceMetadata deviceMetadata = deviceMetadataService.extractMetadata(request);

        // Generate CSRF token
        String csrfToken = UUID.randomUUID().toString();

        // Create secure token
        SecureToken secureToken = SecureToken.builder()
                .tokenId(UUID.randomUUID().toString())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .sessionId(sessionId)
                .userId(userId)
                .deviceMetadata(deviceMetadata)
                .csrfToken(csrfToken)
                .provider(provider)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusSeconds(expirationMillis / 1000))
                .lastUsedAt(LocalDateTime.now())
                .usageCount(0)
                .revoked(false)
                .build();

        // Store token
        tokenStore.put(secureToken.getTokenId(), secureToken);
        sessionToTokenMap.put(sessionId, secureToken.getTokenId());

        // Store in session for quick access
        session.setAttribute("SECURE_TOKEN_ID", secureToken.getTokenId());
        session.setAttribute("CSRF_TOKEN", csrfToken);

        log.info("Created bound token {} for user {} on session {}",
                secureToken.getTokenId(), userId, sessionId);

        return secureToken;
    }

    /**
     * Validate token binding to session and device
     */
    public boolean validateTokenBinding(HttpServletRequest request,
            boolean strictMode) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            log.warn("No session found");
            return false;
        }

        String tokenId = (String) session.getAttribute("SECURE_TOKEN_ID");
        if (tokenId == null) {
            log.warn("No token ID in session");
            return false;
        }

        SecureToken token = tokenStore.get(tokenId);
        if (token == null) {
            log.warn("Token {} not found in store", tokenId);
            return false;
        }

        // Validate token is not revoked or expired
        if (!token.isValid()) {
            log.warn("Token {} is invalid (revoked: {}, expired: {})",
                    tokenId, token.isRevoked(), token.isExpired());
            return false;
        }

        // Validate session binding
        if (!token.getSessionId().equals(session.getId())) {
            log.warn("Session ID mismatch. Token session: {}, Current session: {}",
                    token.getSessionId(), session.getId());
            revokeToken(tokenId, "Session ID mismatch - possible token theft");
            return false;
        }

        // Validate device metadata
        boolean deviceValid = deviceMetadataService.validateDevice(
                request, token.getDeviceMetadata(), strictMode);

        if (!deviceValid) {
            int similarity = deviceMetadataService.calculateSimilarity(
                    request, token.getDeviceMetadata());

            log.warn("Device validation failed. Similarity score: {}%", similarity);

            // If similarity is very low, revoke token
            if (similarity < 50) {
                revokeToken(tokenId, "Device metadata mismatch - possible token hijacking");
                return false;
            }
        }

        // Update last used timestamp
        token.markAsUsed();

        return true;
    }

    /**
     * Get token by session
     */
    public SecureToken getTokenBySession(HttpSession session) {
        if (session == null) {
            return null;
        }

        String tokenId = (String) session.getAttribute("SECURE_TOKEN_ID");
        if (tokenId == null) {
            return null;
        }

        return tokenStore.get(tokenId);
    }

    /**
     * Revoke a token
     */
    public void revokeToken(String tokenId, String reason) {
        SecureToken token = tokenStore.get(tokenId);
        if (token != null) {
            token.revoke(reason);
            log.info("Revoked token {} - Reason: {}", tokenId, reason);
        }
    }

    /**
     * Revoke all tokens for a user
     */
    public void revokeAllUserTokens(String userId, String reason) {
        tokenStore.values().stream()
                .filter(token -> token.getUserId().equals(userId))
                .forEach(token -> token.revoke(reason));

        log.info("Revoked all tokens for user {} - Reason: {}", userId, reason);
    }

    /**
     * Revoke token by session
     */
    public void revokeTokenBySession(String sessionId, String reason) {
        String tokenId = sessionToTokenMap.get(sessionId);
        if (tokenId != null) {
            revokeToken(tokenId, reason);
            sessionToTokenMap.remove(sessionId);
        }
    }

    /**
     * Refresh token with rotation
     */
    public SecureToken refreshToken(String oldRefreshToken,
            String newAccessToken,
            String newRefreshToken,
            HttpServletRequest request,
            long expirationMillis) {
        // Find token by refresh token
        SecureToken oldToken = tokenStore.values().stream()
                .filter(t -> oldRefreshToken.equals(t.getRefreshToken()))
                .findFirst()
                .orElse(null);

        if (oldToken == null || !oldToken.isValid()) {
            log.warn("Invalid refresh token");
            return null;
        }

        // Validate device hasn't changed
        if (!deviceMetadataService.validateDevice(
                request, oldToken.getDeviceMetadata(), false)) {
            log.warn("Device changed during token refresh");
            revokeToken(oldToken.getTokenId(), "Device changed during refresh");
            return null;
        }

        // Revoke old token
        revokeToken(oldToken.getTokenId(), "Token refreshed");

        // Create new token
        return createBoundToken(
                newAccessToken,
                newRefreshToken,
                oldToken.getUserId(),
                oldToken.getProvider(),
                request,
                expirationMillis);
    }

    /**
     * Clean up expired tokens (should be scheduled)
     */
    public void cleanupExpiredTokens() {
        int removed = 0;
        for (Map.Entry<String, SecureToken> entry : tokenStore.entrySet()) {
            SecureToken token = entry.getValue();
            if (token.isExpired() || token.isRevoked()) {
                tokenStore.remove(entry.getKey());
                sessionToTokenMap.remove(token.getSessionId());
                removed++;
            }
        }

        if (removed > 0) {
            log.info("Cleaned up {} expired/revoked tokens", removed);
        }
    }
}
