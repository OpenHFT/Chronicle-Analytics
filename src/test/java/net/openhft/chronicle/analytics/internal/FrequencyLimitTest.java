/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class FrequencyLimitTest {

    private static final int CALLS = 100;

    @TempDir
    Path tempDir;

    private int instanceCounter;

    @Test
    void limitHoldsWhenTheWindowEndWouldOverflow() throws ReflectiveOperationException {
        final CountingAnalytics analytics = newAnalytics(1, Long.MAX_VALUE, TimeUnit.NANOSECONDS);
        // A window that started at a positive nanoTime makes lastSendAttemptNs + duration overflow
        lastSendAttemptNs(analytics).set(Math.max(1, System.nanoTime()));
        sendEvents(analytics, CALLS);
        assertEquals(1, analytics.sent);
    }

    @Test
    void sendsAtMostMessagesPerWindow() {
        final CountingAnalytics analytics = newAnalytics(5, 1, TimeUnit.HOURS);
        sendEvents(analytics, CALLS);
        assertEquals(5, analytics.sent);
    }

    @Test
    void zeroDurationDisablesTheLimit() {
        final CountingAnalytics analytics = newAnalytics(0, 0, TimeUnit.SECONDS);
        sendEvents(analytics, CALLS);
        assertEquals(CALLS, analytics.sent);
    }

    private CountingAnalytics newAnalytics(final int messages, final long duration, @NotNull final TimeUnit timeUnit) {
        final int idx = ++instanceCounter;
        final VanillaAnalyticsBuilder builder = new VanillaAnalyticsBuilder("G-TEST", "secret");
        builder.withFrequencyLimit(messages, duration, timeUnit);
        builder.withClientIdFileName(tempDir.resolve("client-" + idx + ".id").toString());
        builder.withUrl("https://example.invalid");
        builder.withErrorLogger(s -> {
        });
        builder.withDebugLogger(s -> {
        });
        final CountingAnalytics analytics = new CountingAnalytics(builder, tempDir.resolve("analytics-" + idx + ".last"));
        assertFalse(analytics.muted);
        return analytics;
    }

    private static void sendEvents(@NotNull final CountingAnalytics analytics, final int calls) {
        for (int i = 0; i < calls; i++) {
            analytics.sendEvent("event", Collections.emptyMap());
        }
    }

    private static AtomicLong lastSendAttemptNs(@NotNull final AbstractGoogleAnalytics analytics) throws ReflectiveOperationException {
        final Field field = AbstractGoogleAnalytics.class.getDeclaredField("lastSendAttemptNs");
        field.setAccessible(true);
        return (AtomicLong) field.get(analytics);
    }

    private static final class CountingAnalytics extends AbstractGoogleAnalytics {

        private int sent;

        private CountingAnalytics(@NotNull final AnalyticsConfiguration configuration, Path throttleFile) {
            super(configuration, throttleFile, 12_345);
        }

        @Override
        void httpSend(@NotNull final String eventName, @NotNull final Map<String, String> eventParameters) {
            sent++;
        }
    }
}
