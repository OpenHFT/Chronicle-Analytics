/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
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

}
