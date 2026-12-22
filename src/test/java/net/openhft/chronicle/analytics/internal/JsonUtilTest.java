/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class JsonUtilTest {

    @Test
    void escapeKeepsShortEscapes() {
        assertEquals("a\\\\b\\\"c\\b\\f\\n\\r\\t", JsonUtil.escape("a\\b\"c\b\f\n\r\t"));
    }

    @Test
    void escapeLeavesPrintableTextUnchanged() {
        assertEquals("plain text 123 \u00e9", JsonUtil.escape("plain text 123 \u00e9"));
    }

    @Test
    void escapeOtherControlCharactersAsUnicodeEscapes() {
        assertEquals("a\\u0001b", JsonUtil.escape("a\u0001b"));
        assertEquals("\\u0000\\u000b\\u001f", JsonUtil.escape("\u0000\u000b\u001f"));
    }

    @Test
    void escapeAllControlCharactersBelowSpace() {
        for (char c = 0; c < 0x20; c++) {
            final String escaped = JsonUtil.escape(String.valueOf(c));
            assertTrue(escaped.startsWith("\\"), "U+" + Integer.toHexString(c) + " -> " + escaped);
            assertFalse(containsControlCharacter(escaped), "U+" + Integer.toHexString(c));
        }
        assertEquals(" ", JsonUtil.escape(" "));
    }

    @Test
    void jsonForEscapesControlCharactersInParametersAndUserProperties() {
        final Map<String, String> params = Collections.singletonMap("k", "a\u0001b");
        final Map<String, String> userProperties = Collections.singletonMap("p", "x\u001fy");
        final String json = GoogleAnalytics4.jsonFor("ev", "cid", params, userProperties);
        assertTrue(json.contains("\"k\": \"a\\u0001b\""), json);
        assertTrue(json.contains("\"value\": \"x\\u001fy\""), json);
        assertFalse(json.contains("\u0001"), json);
        assertFalse(json.contains("\u001f"), json);
    }

    private static boolean containsControlCharacter(final String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) < 0x20) {
                return true;
            }
        }
        return false;
    }
}
