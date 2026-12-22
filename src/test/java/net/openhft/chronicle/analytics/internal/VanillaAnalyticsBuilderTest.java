/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import net.openhft.chronicle.analytics.Analytics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class VanillaAnalyticsBuilderTest {

    private static final String MEASUREMENT_ID = "M";
    private static final String API_SECRET = "S";
    private static final String TEST_STRING0 = "kisdf13273g111sJHJH";
    private static final String TEST_STRING1 = "23084kjgheai7tahk22";
    private static final Consumer<String> TEST_LOGGER = System.out::println;

    @Test
    void putUserProperty() {
        final VanillaAnalyticsBuilder builder = newInstance();
        builder.putUserProperty(TEST_STRING0, TEST_STRING1);
        assertEquals(Collections.singletonMap(TEST_STRING0, TEST_STRING1), builder.userProperties());
    }

    @Test
    void putEventParameter() {
        final VanillaAnalyticsBuilder builder = newInstance();
        builder.putEventParameter(TEST_STRING0, TEST_STRING1);
        assertEquals(Collections.singletonMap(TEST_STRING0, TEST_STRING1), builder.eventParameters());
    }

    @Test
    void zeroAllowanceRejectsAnEnabledWindowBeforeChangingSettings() {
        VanillaAnalyticsBuilder builder = newInstance();
        builder.withFrequencyLimit(2, 3, TimeUnit.MINUTES);

        assertThrows(IllegalArgumentException.class,
                () -> builder.withFrequencyLimit(0, 1, TimeUnit.NANOSECONDS));
        assertEquals(2, builder.messages());
        assertEquals(3L, builder.duration());
        assertEquals(TimeUnit.MINUTES, builder.timeUnit());
    }

    @Test
    void zeroAllowanceWithZeroDurationDisablesLimiting() {
        VanillaAnalyticsBuilder builder = newInstance();
        builder.withFrequencyLimit(2, 3, TimeUnit.MINUTES);
        assertSame(builder, builder.withFrequencyLimit(0, 0, TimeUnit.SECONDS));
        assertEquals(0, builder.messages());
        assertEquals(0L, builder.duration());
    }

    @Test
    void withFrequencyLimit() {
        final Analytics.Builder builder = newInstance();
        assertThrows(IllegalArgumentException.class, () ->
                builder.withFrequencyLimit(1, -1, TimeUnit.SECONDS)
        );
    }

    @Test
    void withFrequencyLimit2() {
        assertNotNull(newInstance().withFrequencyLimit(1, 1, TimeUnit.SECONDS));
    }

    @Test
    void withErrorLogger() {
        assertSame(TEST_LOGGER, ((VanillaAnalyticsBuilder) newInstance().withErrorLogger(TEST_LOGGER)).errorLogger());
    }

    @Test
    void withErrorLoggerSuper() {
        final AtomicReference<CharSequence> reference = new AtomicReference<>();
        final Consumer<? super String> consumer = (Consumer<CharSequence>) reference::set;

        final Consumer<String> returnedConsumer = ((VanillaAnalyticsBuilder) newInstance().withErrorLogger(consumer)).errorLogger();

        final String s = "Tryggve";

        returnedConsumer.accept(s);
        assertEquals(s, reference.get());
    }

    @Test
    void withDebugLogger() {
        assertSame(TEST_LOGGER, ((VanillaAnalyticsBuilder) newInstance().withDebugLogger(TEST_LOGGER)).debugLogger());
    }

    @Test
    void withClientIdFileName() {
        assertEquals(TEST_STRING0, ((VanillaAnalyticsBuilder) newInstance().withClientIdFileName(TEST_STRING0)).clientIdFileName());
    }

    @Test
    void withReportDespiteJUnit(@TempDir Path directory) {
        VanillaAnalyticsBuilder builder = newInstance().withLastUsedFilePath(directory.resolve("last"));
        builder.withClientIdFileName(directory.resolve("client.id").toString());
        assertInstanceOf(GoogleAnalytics4.class, builder.withReportDespiteJUnit().build());
    }

    @Test
    void withReportDespiteJUnit2() {
        final Analytics analytics = newInstance().build();
        assertInstanceOf(MuteAnalytics.class, analytics);
    }

    @Test
    void withUrl() {
        assertEquals(TEST_STRING0, ((VanillaAnalyticsBuilder) newInstance().withUrl(TEST_STRING0)).url());
    }

    @Test
    void build() {
        assertNotNull(newInstance().build());

        final Analytics.Builder builder = newInstance();
        builder.build();
        // should fail the second time
        assertThrows(IllegalStateException.class, builder::build);
    }

    @Test
    void measurementId() {
        assertNotNull(newInstance().measurementId());
        assertEquals(MEASUREMENT_ID, newInstance().measurementId());
    }

    @Test
    void apiSecret() {
        assertNotNull(newInstance().apiSecret());
        assertEquals(API_SECRET, newInstance().apiSecret());
    }

    @Test
    void userProperties() {
        assertNotNull(newInstance().userProperties());
        assertTrue(newInstance().userProperties().isEmpty());
    }

    @Test
    void eventParameters() {
        assertNotNull(newInstance().eventParameters());
        assertTrue(newInstance().eventParameters().isEmpty());
    }

    @Test
    void errorLogger() {
        assertNotNull(newInstance().errorLogger());
    }

    @Test
    void debugLogger() {
        assertNotNull(newInstance().debugLogger());
    }

    @Test
    void duration() {
        assertEquals(0L, newInstance().duration());
    }

    @Test
    void timeUnit() {
        assertNotNull(newInstance().timeUnit());
    }

    @Test
    void fileName() {
        final String defaultFileName = System.getProperty("user.home") + "/.chronicle.analytics.client.id";
        assertEquals(defaultFileName, newInstance().clientIdFileName());
    }

    @Test
    void url() {
        final String defaultUrl = "https://www.google-analytics.com/mp/collect";
        assertEquals(defaultUrl, newInstance().url());
    }

    private VanillaAnalyticsBuilder newInstance() {
        return new VanillaAnalyticsBuilder(MEASUREMENT_ID, API_SECRET);
    }
}
