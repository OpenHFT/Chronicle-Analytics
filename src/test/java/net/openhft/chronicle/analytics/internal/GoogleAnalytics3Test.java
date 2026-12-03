/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class GoogleAnalytics3Test {

    @TempDir
    Path tempDir;

    @Test
    void bodyForIncludesBuilderAndAdditionalParameters() throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        final Map<String, String> builderEventParameters = new LinkedHashMap<>();
        builderEventParameters.put("app_version", "9.9.9");
        builderEventParameters.put("builderKey", "builderValue");

        final Map<String, String> userProperties = new LinkedHashMap<>();
        userProperties.put("userKey", "userValue");

        final VanillaAnalyticsBuilder builder = new VanillaAnalyticsBuilder("UA-TEST-123", "secret")
                .withLastUsedFilePath(tempDir.resolve("ga3.last"))
                .withSecondOfDaySupplier(() -> 10);
        builder.withClientIdFileName(tempDir.resolve("client.id").toString())
                .withReportDespiteJUnit();
        userProperties.forEach(builder::putUserProperty);
        builderEventParameters.forEach(builder::putEventParameter);

        final GoogleAnalytics3 analytics = (GoogleAnalytics3) builder.build();

        final Map<String, String> merged = new LinkedHashMap<>(builderEventParameters);
        merged.put("extraKey", "extraValue");

        final Method bodyFor = GoogleAnalytics3.class.getDeclaredMethod(
                "bodyFor",
                String.class,
                String.class,
                Map.class,
                Map.class
        );
        bodyFor.setAccessible(true);

        final String payload = (String) bodyFor.invoke(analytics, "boot", "client-123", merged, userProperties);

        assertTrue(payload.contains("tid=UA-TEST-123"));
        assertTrue(payload.contains("cid=client-123"));
        assertTrue(payload.contains("cd=boot"));
        assertTrue(payload.contains("an=secret"));
        assertTrue(payload.contains("av=9.9.9"));
        assertTrue(payload.contains("cd1=builderValue"));
        assertTrue(payload.contains("cd2=extraValue"));
        assertTrue(payload.contains("cd3=userValue"));
        assertFalse(merged.containsKey("app_version"));
    }

    @Test
    void customDimensionValuesAreUrlEncoded() throws ReflectiveOperationException {
        final Map<String, String> eventParameters = new LinkedHashMap<>();
        eventParameters.put("p", "a&tid=UA-x");
        final Map<String, String> userProperties = new LinkedHashMap<>();
        userProperties.put("java_vendor", "Oracle Corporation");
        userProperties.put("plus", "1+1");

        final String payload = invokeBodyFor(eventParameters, userProperties);
        final List<String> params = Arrays.asList(payload.split("&"));

        assertTrue(params.contains("cd1=a%26tid%3DUA-x"), payload);
        assertTrue(params.contains("cd2=Oracle+Corporation"), payload);
        assertTrue(params.contains("cd3=1%2B1"), payload);
        assertEquals(1, params.stream().filter(s -> s.startsWith("tid=")).count(), payload);
        assertFalse(payload.contains(" "), payload);
    }

    @Test
    void customDimensionKeysAreLocaleIndependent() throws ReflectiveOperationException {
        final Map<String, String> eventParameters = new LinkedHashMap<>();
        eventParameters.put("k", "v");
        final Map<String, String> userProperties = new LinkedHashMap<>();
        userProperties.put("os", "linux");
        userProperties.put("jvm", "21");

        final Locale saved = Locale.getDefault();
        final Locale.Category[] categories = Locale.Category.values();
        final Locale[] savedCategories = new Locale[categories.length];
        for (int i = 0; i < categories.length; i++)
            savedCategories[i] = Locale.getDefault(categories[i]);
        try {
            for (String tag : new String[]{"ar-EG", "hi-IN-u-nu-deva", "th-TH-u-nu-thai"}) {
                Locale.setDefault(Locale.forLanguageTag(tag));
                final String payload = invokeBodyFor(new LinkedHashMap<>(eventParameters), userProperties);
                assertTrue(payload.endsWith("&cd1=v&cd2=linux&cd3=21"), tag + " -> " + payload);
            }
        } finally {
            Locale.setDefault(saved);
            for (int i = 0; i < categories.length; i++)
                Locale.setDefault(categories[i], savedCategories[i]);
        }
    }

    @Test
    void nullDimensionValuesAreRejected() {
        Map<String, String> dimensions = new LinkedHashMap<>();
        dimensions.put("desk", null);
        InvocationTargetException failure = assertThrows(InvocationTargetException.class,
                () -> invokeBodyFor(dimensions, Collections.emptyMap()));
        assertEquals(NullPointerException.class, failure.getCause().getClass());
    }

    private String invokeBodyFor(final Map<String, String> eventParameters,
                                 final Map<String, String> userProperties) throws ReflectiveOperationException {
        final VanillaAnalyticsBuilder builder = new VanillaAnalyticsBuilder("UA-12345-1", "app")
                .withLastUsedFilePath(tempDir.resolve("dimension.last"))
                .withSecondOfDaySupplier(() -> 10);
        builder.withClientIdFileName(tempDir.resolve("client.id").toString()).withReportDespiteJUnit();
        userProperties.forEach(builder::putUserProperty);
        final GoogleAnalytics3 analytics = (GoogleAnalytics3) builder.build();
        final Method bodyFor = GoogleAnalytics3.class.getDeclaredMethod(
                "bodyFor",
                String.class,
                String.class,
                Map.class,
                Map.class
        );
        bodyFor.setAccessible(true);
        return (String) bodyFor.invoke(analytics, "started", "cid0", eventParameters, userProperties);
    }
}
