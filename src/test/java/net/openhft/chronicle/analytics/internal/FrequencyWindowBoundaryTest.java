/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.junit.jupiter.api.Test;

import static net.openhft.chronicle.analytics.internal.AbstractGoogleAnalytics.windowExpired;
import static org.junit.jupiter.api.Assertions.*;

class FrequencyWindowBoundaryTest {
    @Test
    void equalityStillBelongsToTheCurrentWindow() {
        assertFalse(windowExpired(0, 10, 10));
        assertTrue(windowExpired(0, 11, 10));
        assertFalse(windowExpired(-10, 0, 10));
        assertTrue(windowExpired(-10, 1, 10));
    }

    @Test
    void elapsedTimeSurvivesSignedClockWrap() {
        assertFalse(windowExpired(Long.MAX_VALUE - 4, Long.MIN_VALUE + 5, 10));
        assertTrue(windowExpired(Long.MAX_VALUE - 4, Long.MIN_VALUE + 6, 10));
        assertFalse(windowExpired(1, 2, Long.MAX_VALUE));
    }
}
