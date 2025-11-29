package com.example.oauth2security.security.service;

import com.example.oauth2security.model.DeviceMetadata;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for extracting and validating device metadata
 */
@Slf4j
@Service
public class DeviceMetadataService {

    private static final Pattern BROWSER_PATTERN = Pattern.compile("(Chrome|Firefox|Safari|Edge|Opera)/(\\d+\\.\\d+)");
    private static final Pattern OS_PATTERN = Pattern.compile("(Windows|Mac OS X|Linux|Android|iOS)");

    /**
     * Extract device metadata from HTTP request
     */
    public DeviceMetadata extractMetadata(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        String ipAddress = getClientIpAddress(request);
        String deviceFingerprint = request.getHeader("X-Device-Fingerprint");

        DeviceMetadata metadata = DeviceMetadata.builder()
                .userAgent(userAgent != null ? userAgent : "Unknown")
                .ipAddress(ipAddress)
                .deviceFingerprint(deviceFingerprint)
                .firstSeen(LocalDateTime.now())
                .lastSeen(LocalDateTime.now())
                .build();

        // Extract browser information
        if (userAgent != null) {
            metadata.setBrowserName(extractBrowser(userAgent));
            metadata.setOperatingSystem(extractOS(userAgent));
            metadata.setDeviceType(detectDeviceType(userAgent));
        }

        log.debug("Extracted device metadata: {}", metadata);
        return metadata;
    }

    /**
     * Get client IP address, considering proxies
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String[] headerNames = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_X_FORWARDED_FOR",
                "HTTP_X_FORWARDED",
                "HTTP_X_CLUSTER_CLIENT_IP",
                "HTTP_CLIENT_IP",
                "HTTP_FORWARDED_FOR",
                "HTTP_FORWARDED",
                "HTTP_VIA",
                "REMOTE_ADDR"
        };

        for (String header : headerNames) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For can contain multiple IPs, take the first one
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        return request.getRemoteAddr();
    }

    /**
     * Extract browser name from User-Agent
     */
    private String extractBrowser(String userAgent) {
        Matcher matcher = BROWSER_PATTERN.matcher(userAgent);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "Unknown";
    }

    /**
     * Extract operating system from User-Agent
     */
    private String extractOS(String userAgent) {
        Matcher matcher = OS_PATTERN.matcher(userAgent);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "Unknown";
    }

    /**
     * Detect device type from User-Agent
     */
    private String detectDeviceType(String userAgent) {
        String ua = userAgent.toLowerCase();

        if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")) {
            return "Mobile";
        } else if (ua.contains("tablet") || ua.contains("ipad")) {
            return "Tablet";
        } else {
            return "Desktop";
        }
    }

    /**
     * Validate if current request matches stored device metadata
     */
    public boolean validateDevice(HttpServletRequest request,
            DeviceMetadata storedMetadata,
            boolean strictMode) {
        if (storedMetadata == null) {
            log.warn("No stored device metadata found");
            return false;
        }

        DeviceMetadata currentMetadata = extractMetadata(request);
        boolean matches = storedMetadata.matches(currentMetadata, strictMode);

        if (!matches) {
            log.warn("Device metadata mismatch. Stored: {}, Current: {}",
                    storedMetadata, currentMetadata);
        }

        return matches;
    }

    /**
     * Calculate similarity score between current and stored device
     */
    public int calculateSimilarity(HttpServletRequest request,
            DeviceMetadata storedMetadata) {
        if (storedMetadata == null) {
            return 0;
        }

        DeviceMetadata currentMetadata = extractMetadata(request);
        return storedMetadata.calculateSimilarity(currentMetadata);
    }
}
