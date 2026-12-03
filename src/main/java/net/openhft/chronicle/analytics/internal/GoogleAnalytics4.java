/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import net.openhft.chronicle.analytics.Analytics;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static java.util.stream.Collectors.joining;
import static net.openhft.chronicle.analytics.internal.JsonUtil.asElement;
import static net.openhft.chronicle.analytics.internal.JsonUtil.jsonElement;

/**
 * {@link Analytics} implementation that targets the Google Analytics 4 measurement protocol.
 *
 * <p>Events are rendered as JSON documents in the format expected by GA4's HTTP API and submitted
 * asynchronously via {@link HttpUtil#send(String, String, java.util.function.Consumer, java.util.function.Consumer)}.
 * Frequency limiting, client identifiers, and muting semantics are provided by
 * {@link AbstractGoogleAnalytics}.
 */
final class GoogleAnalytics4 extends AbstractGoogleAnalytics implements Analytics {

    GoogleAnalytics4(@NotNull final AnalyticsConfiguration configuration, Path lastUsedPath, int currentSecondOfDay) {
        super(configuration, lastUsedPath, currentSecondOfDay);
    }

    void httpSend(@NotNull String eventName, @NotNull final Map<String, String> eventParameters) {
        final String url = configuration().url() + "?measurement_id=" + urlEncode(configuration().measurementId()) + "&api_secret=" + urlEncode(configuration().apiSecret());
        final String json = jsonFor(eventName, clientId(), eventParameters, configuration().userProperties());
        HttpUtil.send(url, json, configuration().errorLogger(), configuration().debugLogger());
    }

    static String jsonFor(@NotNull final String eventName,
                          @NotNull final String clientId,
                          @NotNull final Map<String, String> eventParameters,
                          @NotNull final Map<String, String> userProperties) {
        return Stream.of(
                "{",
                jsonElement(" ", "clientId", clientId) + ',',
                jsonElement(" ", "userId", clientId) + ',',
                jsonElement(" ", "nonPersonalizedAds", true) + ',',
                ' ' + asElement("events") + ": [{",
                jsonElement("  ", "name", eventName) + ',',
                "  " + asElement("params") + ": {",
                renderMap(eventParameters, e -> jsonElement("   ", e.getKey(), e.getValue())),
                "  }",
                " }],",
                ' ' + asElement("userProperties") + ": {",
                renderMap(userProperties, GoogleAnalytics4::userProperty),
                " }",
                "}"
        ).collect(joining(JsonUtil.nl()));
    }

    static String userProperty(final Map.Entry<String, String> userProperty) {
        return String.format("  %s: {%n %s%n  }", asElement(userProperty.getKey()), jsonElement("   ", "value", userProperty.getValue()));
    }

    static String renderMap(@NotNull final Map<String, String> map, @NotNull final Function<Map.Entry<String, String>, String> mapper) {
        return map.entrySet().stream()
                .map(mapper)
                .collect(joining(String.format(",%n")));
    }
}
