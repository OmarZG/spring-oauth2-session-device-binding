package com.example.oauth2security.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Secure token that binds OAuth2 token to session and device
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecureToken implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Unique token identifier
     */
    private String tokenId;

    /**
     * The actual OAuth2 access token
     */
    private String accessToken;

    /**
     * OAuth2 refresh token
     */
    private String refreshToken;

    /**
     * Session ID this token is bound to
     */
    private String sessionId;

    /**
     * User identifier
     */
    private String userId;

    /**
     * Device metadata at the time of token creation
     */
    private DeviceMetadata deviceMetadata;

    /**
     * CSRF token associated with this session
     */
    private String csrfToken;

    /**
     * Token creation timestamp
     */
    private LocalDateTime createdAt;

    /**
     * Token expiration timestamp
     */
    private LocalDateTime expiresAt;

    /**
     * Last time token was used
     */
    private LocalDateTime lastUsedAt;

    /**
     * Number of times token has been used
     */
    private int usageCount;

    /**
     * Whether token has been revoked
     */
    private boolean revoked;

    /**
     * Reason for revocation (if applicable)
     */
    private String revocationReason;

    /**
     * OAuth2 provider (google, github, etc.)
     */
    private String provider;

    /**
     * Check if token is valid
     */
    public boolean isValid() {
        return !revoked &&
                expiresAt != null &&
                LocalDateTime.now().isBefore(expiresAt);
    }

    /**
     * Check if token is expired
     */
    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    /**
     * Revoke the token
     */
    public void revoke(String reason) {
        this.revoked = true;
        this.revocationReason = reason;
    }

    /**
     * Update last used timestamp and increment usage count
     */
    public void markAsUsed() {
        this.lastUsedAt = LocalDateTime.now();
        this.usageCount++;
    }
}
