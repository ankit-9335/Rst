package com.dalchini.common.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SanitizationUtilTest {

    @Test
    @DisplayName("stripHtml removes script tags and inline content")
    void testStripHtmlScriptTags() {
        String input = "Please deliver quickly <script>alert('xss')</script> thank you";
        String sanitized = SanitizationUtil.stripHtml(input);
        assertThat(sanitized).isEqualTo("Please deliver quickly  thank you");
    }

    @Test
    @DisplayName("stripHtml removes dangerous event handlers and javascript pseudo-protocols")
    void testStripHtmlEventHandlers() {
        String input = "<a href=\"javascript:doEvil()\" onclick=\"steal()\">Click here</a>";
        String sanitized = SanitizationUtil.stripHtml(input);
        assertThat(sanitized).isEqualTo("Click here");
    }

    @Test
    @DisplayName("stripHtml strips common formatting tags")
    void testStripHtmlBasicTags() {
        String input = "<b>Ring bell</b> and leave at <i>door</i>";
        String sanitized = SanitizationUtil.stripHtml(input);
        assertThat(sanitized).isEqualTo("Ring bell and leave at door");
    }

    @Test
    @DisplayName("stripHtml returns null for null input")
    void testStripHtmlNull() {
        assertThat(SanitizationUtil.stripHtml(null)).isNull();
    }

    @Test
    @DisplayName("escapeHtml encodes special HTML characters")
    void testEscapeHtml() {
        String input = "Tom & Jerry <cartoon> 'favorites' \"series\"";
        String escaped = SanitizationUtil.escapeHtml(input);
        assertThat(escaped)
                .isEqualTo("Tom &amp; Jerry &lt;cartoon&gt; &#x27;favorites&#x27; &quot;series&quot;");
        assertThat(SanitizationUtil.escapeHtml(null)).isNull();
    }

    @Test
    @DisplayName("sanitizeText cleans normal text without alteration")
    void testSanitizeTextNormal() {
        String normal = "Extra spicy, no onions please.";
        assertThat(SanitizationUtil.sanitizeText(normal)).isEqualTo(normal);
    }
}
