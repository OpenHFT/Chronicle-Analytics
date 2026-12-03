/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import net.openhft.chronicle.analytics.Analytics;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static net.openhft.chronicle.analytics.internal.FilesUtil.isSameAsLastUsedFileTimeStampSecond;

/**
 * Common base for Chronicle analytics implementations that post events to Google Analytics.
 * <p>
 * Handles persistent client id resolution, host-level muting to avoid bursts when many JVMs start
 * simultaneously, and lightweight rate limiting via {@link #attemptToSend()}. Subclasses only need
 * to implement {@link #httpSend(String, Map)} to push a fully prepared event payload to the target
 * endpoint.
 */
abstract class AbstractGoogleAnalytics implements Analytics {

    private final AnalyticsConfiguration configuration;
    private final String clientId;
    private final AtomicLong lastSendAttemptNs = new AtomicLong();
    private final AtomicInteger sentMessages = new AtomicInteger();
    final boolean muted;

    AbstractGoogleAnalytics(@NotNull final AnalyticsConfiguration configuration, Path lastUsedPath, int currentSecondOfDay) {
        this.configuration = configuration;
        this.clientId = FilesUtil.acquireClientId(configuration.clientIdFileName(), configuration.debugLogger());
        this.muted = isSameAsLastUsedFileTimeStampSecond(lastUsedPath, currentSecondOfDay);
    }

    @Override
    public void sendEvent(@NotNull final String name, @NotNull final Map<String, String> additionalEventParameters) {
        if (attemptToSend()) {
            if (additionalEventParameters.isEmpty()) {
                httpSend(name, configuration.eventParameters());
            } else {
                final Map<String, String> mergedEventParameters = new LinkedHashMap<>(configuration.eventParameters());
                mergedEventParameters.putAll(additionalEventParameters);
                httpSend(name, mergedEventParameters);
            }
        }
    }

    abstract void httpSend(@NotNull String eventName, @NotNull final Map<String, String> eventParameters);

    boolean attemptToSend() {
        if (muted) {
            // Prevent a call storm if many instances are started on the same machine
            return false;
        }
        if (configuration.duration() > 0) {
            final long now = System.nanoTime();
            if (windowExpired(lastSendAttemptNs.get(), now, configuration.timeUnit().toNanos(configuration.duration()))) {
                // Reset
                lastSendAttemptNs.set(now);
                sentMessages.set(1);
            } else {
                if (sentMessages.getAndIncrement() >= configuration.messages()) {
                    // Drop the send event because we have exceeded
                    // the max number of messages per duration
                    return false;
                }
            }
        }
        return true;
    }

    static boolean windowExpired(long startNs, long nowNs, long durationNs) {
        return nowNs - startNs > durationNs;
    }

    AnalyticsConfiguration configuration() {
        return configuration;
    }

    String clientId() {
        return clientId;
    }

    String urlEncode(String s) {
        return HttpUtil.urlEncode(s, configuration().errorLogger());
    }
}
