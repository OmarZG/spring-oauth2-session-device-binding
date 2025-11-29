package com.example.oauth2security.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Device metadata captured during authentication
 * Used to validate subsequent requests and detect token theft
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceMetadata implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * User-Agent string from the browser/client
     */
    private String userAgent;

    /**
     * IP address of the client
     */
    private String ipAddress;

    /**
     * Custom device fingerprint (can be generated client-side)
     * Combines browser features, screen resolution, timezone, etc.
     */
    private String deviceFingerprint;

    /**
     * Geographic location (optional, can be derived from IP)
     */
    private String location;

    /**
     * Timestamp when device was first registered
     */
    private LocalDateTime firstSeen;

    /**
     * Timestamp of last activity
     */
    private LocalDateTime lastSeen;

    /**
     * Browser name extracted from User-Agent
     */
    private String browserName;

    /**
     * Operating system extracted from User-Agent
     */
    private String operatingSystem;

    /**
     * Device type (mobile, tablet, desktop)
     */
    private String deviceType;

    /**
     * Check if device metadata matches another device
     */
    public boolean matches(DeviceMetadata other, boolean strictMode) {
        if (other == null) {
            return false;
        }

        // In strict mode, all fields must match
        if (strictMode) {
            return this.userAgent.equals(other.userAgent) &&
                    this.ipAddress.equals(other.ipAddress) &&
                    (this.deviceFingerprint == null ||
                            this.deviceFingerprint.equals(other.deviceFingerprint));
        }

        // In relaxed mode, allow IP changes but validate User-Agent
        return this.userAgent.equals(other.userAgent);
    }

    /**
     * Calculate a similarity score between devices (0-100)
     */
    public int calculateSimilarity(DeviceMetadata other) {
        if (other == null) {
            return 0;
        }

        int score = 0;
        int totalChecks = 0;

        // User-Agent check (weight: 30)
        totalChecks += 30;
        if (this.userAgent != null && this.userAgent.equals(other.userAgent)) {
            score += 30;
        }

        // IP Address check (weight: 20)
        totalChecks += 20;
        if (this.ipAddress != null && this.ipAddress.equals(other.ipAddress)) {
            score += 20;
        }

        // Device fingerprint check (weight: 30)
        totalChecks += 30;
        if (this.deviceFingerprint != null &&
                this.deviceFingerprint.equals(other.deviceFingerprint)) {
            score += 30;
        }

        // Browser check (weight: 10)
        totalChecks += 10;
        if (this.browserName != null && this.browserName.equals(other.browserName)) {
            score += 10;
        }

        // OS check (weight: 10)
        totalChecks += 10;
        if (this.operatingSystem != null &&
                this.operatingSystem.equals(other.operatingSystem)) {
            score += 10;
        }

        return (score * 100) / totalChecks;
    }
}
