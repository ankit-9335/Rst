package com.dalchini.common.util;

import java.util.regex.Pattern;

/**
 * Utility for sanitizing user-supplied free-text fields against XSS and injection attacks.
 */
public final class SanitizationUtil {

    private static final Pattern SCRIPT_PATTERN = Pattern.compile(
            "<script[^>]*>(.*?)</script>|<script[^>]*>|</script>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern DANGEROUS_ATTRIBUTES = Pattern.compile(
            "\\bon\\w+\\s*=\\s*['\"].*?['\"]|javascript:\\s*[^\\s'\"]*", Pattern.CASE_INSENSITIVE);

    private static final Pattern HTML_TAGS = Pattern.compile("<[^>]+>");

    private SanitizationUtil() {
    }

    /**
     * Strips all HTML tags and script fragments from input string.
     */
    public static String stripHtml(String input) {
        if (input == null) {
            return null;
        }
        String sanitized = SCRIPT_PATTERN.matcher(input).replaceAll("");
        sanitized = DANGEROUS_ATTRIBUTES.matcher(sanitized).replaceAll("");
        sanitized = HTML_TAGS.matcher(sanitized).replaceAll("");
        return sanitized.trim();
    }

    /**
     * Escapes critical HTML characters (&, <, >, ", ').
     */
    public static String escapeHtml(String input) {
        if (input == null) {
            return null;
        }
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    /**
     * Sanitizes free-text instructions or notes by stripping HTML and script patterns.
     */
    public static String sanitizeText(String text) {
        if (text == null) {
            return null;
        }
        return stripHtml(text);
    }
}
