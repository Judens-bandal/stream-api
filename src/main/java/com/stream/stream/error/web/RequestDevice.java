package com.stream.stream.error.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import ua_parser.Client;
import ua_parser.Parser;

public record RequestDevice(String device, String os) {
    private static final Parser PARSER = new Parser();

    public static RequestDevice fromRequest(HttpServletRequest request) {
        if (request == null) {
            return new RequestDevice(null, null);
        }
        RequestDevice parsed = fromUserAgent(request.getHeader("User-Agent"));

        String platform = cleanHeader(request.getHeader("Sec-CH-UA-Platform"));
        String model = cleanHeader(request.getHeader("Sec-CH-UA-Model"));
        String mobile = cleanHeader(request.getHeader("Sec-CH-UA-Mobile"));

        String os = firstNonBlank(parsed.os(), normalizePlatform(platform));
        String device = firstNonBlank(
                parsed.device(),
                blankToNull(model),
                "?1".equals(mobile) ? "Mobile" : null
        );

        return new RequestDevice(device, os);
    }

    public static RequestDevice fromUserAgent(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return new RequestDevice(null, null);
        }

        String lower = userAgent.toLowerCase(Locale.ROOT);
        if (lower.startsWith("postmanruntime/")) {
            return new RequestDevice("Postman", null);
        }
        if (lower.startsWith("curl/")) {
            return new RequestDevice("CLI", null);
        }

        Client client = PARSER.parse(userAgent);
        String device = known(client.device.family);
        String os = known(client.os.family);

        // Modern iPads in desktop mode often report Macintosh + Mobile/Touch hints
        if ("Mac OS X".equals(os) && device == null && lower.contains("mobile")) {
            device = "iPad";
            os = "iOS";
        }

        return new RequestDevice(device, os);
    }

    private static String known(String value) {
        if (value == null || value.isBlank() || "Other".equalsIgnoreCase(value)) {
            return null;
        }
        return value;
    }

    private static String cleanHeader(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.replace("\"", "").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private static String normalizePlatform(String platform) {
        if (platform == null) {
            return null;
        }
        return switch (platform.toLowerCase(Locale.ROOT)) {
            case "macos", "mac os x" -> "Mac OS X";
            case "ios" -> "iOS";
            case "android" -> "Android";
            case "windows" -> "Windows";
            case "linux" -> "Linux";
            default -> platform;
        };
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }

    private static String firstNonBlank(String first, String... fallbacks) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        for (String fallback : fallbacks) {
            if (fallback != null && !fallback.isBlank()) {
                return fallback;
            }
        }
        return null;
    }
}