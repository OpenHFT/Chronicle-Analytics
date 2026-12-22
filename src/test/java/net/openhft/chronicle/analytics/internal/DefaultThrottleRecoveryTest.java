/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import net.openhft.chronicle.analytics.Analytics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class DefaultThrottleRecoveryTest {
    @Test
    void defaultBuilderRecoversMalformedTimestamp(@TempDir Path directory) throws Exception {
        Path timestamp = directory.resolve(".chronicle.analytics.last");
        Files.write(timestamp, "invalid".getBytes(UTF_8));
        Path output = directory.resolve("builder.log");
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        Process builder = new ProcessBuilder(java, "-Duser.home=" + directory, "-cp", classpath,
                DefaultThrottleRecoveryTest.class.getName()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(builder.waitFor(30, TimeUnit.SECONDS), "Builder process timed out");
            assertEquals(0, builder.exitValue(), new String(Files.readAllBytes(output), UTF_8));
            int second = Integer.parseInt(new String(Files.readAllBytes(timestamp), UTF_8));
            assertTrue(second >= 0 && second < 86400);
        } finally {
            builder.destroyForcibly();
        }
    }

    public static void main(String[] args) {
        Analytics.builder("G-TEST", "test").withReportDespiteJUnit().build();
    }
}
