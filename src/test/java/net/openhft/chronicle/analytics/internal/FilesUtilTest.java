/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import net.openhft.chronicle.analytics.Analytics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilesUtilTest {

    @TempDir
    Path tempDir;

    @Test
    void touchLastContentHandlesMissingParent() {
        final Path missingParentFile = tempDir.resolve("missing").resolve("chronicle-last.txt");
        assertDoesNotThrow(() -> FilesUtil.touchLastContent(missingParentFile, 42));
    }

    @Test
    void removeLastUsedFileTimeStampSecondHandlesDirectory() throws IOException {
        final Path directory = tempDir.resolve(".chronicle.analytics.last");
        Files.createDirectories(directory.resolve("child"));
        assertDoesNotThrow(() -> FilesUtil.removeLastUsedFileTimeStampSecond(directory));
        assertTrue(Files.isDirectory(directory));
    }

    @Test
    void validLastUsedSecondMatchesWithoutRewritingTheFile() throws IOException {
        Path last = tempDir.resolve("last");
        for (String original : Arrays.asList("42\n", "42\r\n")) {
            Files.write(last, original.getBytes(UTF_8));
            assertTrue(FilesUtil.isSameAsLastUsedFileTimeStampSecond(last, 42));
            assertEquals(original, new String(Files.readAllBytes(last), UTF_8));
        }
    }

    @Test
    void malformedLastUsedFileIsTreatedAsAbsentAndRewritten() throws IOException {
        final byte[][] malformed = {
                new byte[0],
                "abc".getBytes(UTF_8),
                "\n".getBytes(UTF_8),
                "12 ".getBytes(UTF_8),
                "99999999999".getBytes(UTF_8),
                {(byte) 0xFF, (byte) 0xFE, '1'}
        };
        for (byte[] content : malformed) {
            final Path customHome = Files.createTempDirectory(tempDir, "home");
            final Path last = customHome.resolve(".chronicle.analytics.last");
            Files.write(last, content);
            final String description = "content " + Arrays.toString(content);

            assertFalse(assertDoesNotThrow(() -> FilesUtil.isSameAsLastUsedFileTimeStampSecond(last, 42), description), description);

            // the bad cookie is replaced with the deterministic second of the day
            final String rewritten = new String(Files.readAllBytes(last), UTF_8);
            assertEquals("42", rewritten, description + " rewritten as " + rewritten);
        }
    }

    @Test
    void malformedLastUsedFileDoesNotBreakBuildAndPreservesThrottlePolicy() throws IOException {
        final Path customHome = tempDir.resolve("buildHome");
        Files.createDirectories(customHome);
        final Path last = customHome.resolve(".chronicle.analytics.last");
        Files.write(last, "abc".getBytes(UTF_8));
        final AtomicInteger second = new AtomicInteger(100);

        final Analytics first = assertDoesNotThrow(() -> new VanillaAnalyticsBuilder("", "")
                .withLastUsedFilePath(last)
                .withSecondOfDaySupplier(second::get)
                .withClientIdFileName(customHome.resolve(".chronicle.analytics.client.id").toString())
                .withReportDespiteJUnit()
                .build());
        assertTrue(first instanceof GoogleAnalytics4);
        assertFalse(((AbstractGoogleAnalytics) first).muted);

        // Same second stays muted
        final AbstractGoogleAnalytics secondInstance = (AbstractGoogleAnalytics) new VanillaAnalyticsBuilder("", "")
                .withLastUsedFilePath(last)
                .withSecondOfDaySupplier(second::get)
                .withClientIdFileName(customHome.resolve(".chronicle.analytics.client.id").toString())
                .withReportDespiteJUnit()
                .build();
        assertTrue(secondInstance.muted);

        // Next second is not muted
        second.incrementAndGet();
        final AbstractGoogleAnalytics thirdInstance = (AbstractGoogleAnalytics) new VanillaAnalyticsBuilder("", "")
                .withLastUsedFilePath(last)
                .withSecondOfDaySupplier(second::get)
                .withClientIdFileName(customHome.resolve(".chronicle.analytics.client.id").toString())
                .withReportDespiteJUnit()
                .build();
        assertFalse(thirdInstance.muted);
    }
}
