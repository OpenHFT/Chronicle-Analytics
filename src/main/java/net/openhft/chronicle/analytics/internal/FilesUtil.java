/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Internal file utilities used by the analytics subsystem.
 *
 * <p>This helper is responsible for persisting and reusing a client identifier and a coarse
 * "last used" timestamp in small files under the user's home directory. These values are used to
 * de-duplicate analytics reporting across JVM restarts and to reduce the chance of many processes
 * emitting events simultaneously.
 */
enum FilesUtil {
    ; // none

    private static final String CHRONICLE_ANALYTICS_LAST_FILE_NAME = "/.chronicle.analytics.last";

    // This tries to read a client id from a "cookie" file in the
    // user's home directory. If that fails, a new random clientId
    // is generated and an attempt is made to save it in said file.
    static String acquireClientId(@NotNull final String clientIdFileName, @NotNull final Consumer<String> debugLogger) {
        final Path path = Paths.get(clientIdFileName);
        try {
            try (Stream<String> lines = Files.lines(path, UTF_8)) {
                return lines
                        .findFirst()
                        .map(UUID::fromString)
                        .orElseThrow(NoSuchElementException::new)
                        .toString();
            }
        } catch (Exception e) {
            debugLogger.accept("Client id file not present: " + path.toAbsolutePath() + ' ' + e);
        }
        final String id = UUID.randomUUID().toString();
        try {
            Files.write(path, id.getBytes(UTF_8));
        } catch (IOException ioe) {
            debugLogger.accept("Unable to create client id file: " + path.toAbsolutePath() + ' ' + ioe);
        }
        return id;
    }

    static boolean isSameAsLastUsedFileTimeStampSecond(@NotNull final Path path, final int currentSecondOfDay) {
        if (matchesLastSecond(path, currentSecondOfDay))
            return true;
        touchLastContent(path, currentSecondOfDay);
        return false;
    }

    static boolean matchesLastSecond(Path path, int currentSecondOfDay) {
        try (BufferedReader reader = Files.newBufferedReader(path, UTF_8)) {
            String firstLine = reader.readLine();
            return firstLine != null && Integer.parseInt(firstLine) == currentSecondOfDay;
        } catch (IOException | NumberFormatException absentOrMalformed) {
            return false;
        }
    }

    static void touchLastContent(Path path, int currentSecondOfDay) {
        try {
            Files.write(path, Integer.toString(currentSecondOfDay).getBytes(UTF_8));
        } catch (IOException ignored) {
            // Not much we can do about it...
        }
    }

    // Just for test purposes
    static void removeLastUsedFileTimeStampSecond(@NotNull final Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ioe) {
            // Just for testing so we do not care so much
            ioe.printStackTrace();
        }
    }

    static Path lastPath() {
        final String fileName = Optional.ofNullable(System.getProperty("user.home"))
                .orElse(".") +
                CHRONICLE_ANALYTICS_LAST_FILE_NAME;
        return Paths.get(fileName);
    }
}
