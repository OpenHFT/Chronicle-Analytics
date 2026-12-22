/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

/**
 * Minimal JSON rendering helpers used by the analytics implementations.
 *
 * <p>This utility focuses on the small subset of JSON needed to construct Google Analytics
 * payloads. It provides simple escaping and element rendering rather than a full JSON library.
 */
final class JsonUtil {

    private static final String NL = String.format("%n");

    private JsonUtil() {
    }

    static String jsonElement(final String indent,
                              final String key,
                              final Object value) {
        return indent + asElement(key) + ": " + asElement(value);
    }

    static String asElement(final Object value) {
        return value instanceof CharSequence
                ? '"' + escape(value.toString()) + '"'
                : value.toString();

    }

    /**
     * Escapes {@code raw} for use inside a JSON string literal.
     *
     * <p>Backslash, double quote and the control characters that have a short form are written as
     * {@code \\}, {@code \"}, {@code \b}, {@code \f}, {@code \n}, {@code \r} and {@code \t}.
     * Every other character below U+0020 is written as a {@code \}{@code uXXXX} escape, as
     * required by RFC 8259. All other characters are copied unchanged.
     */
    static String escape(final String raw) {
        final StringBuilder sb = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            final char c = raw.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '"':
                    sb.append("\\\"");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    static String nl() {
        return NL;
    }
}
