/*
 * Copyright 2013-2025 chronicle.software; SPDX-License-Identifier: Apache-2.0
 */
package net.openhft.chronicle.analytics.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.ClosedFileSystemException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertThrows;

class CookieReadFailureTest {
    @Test
    void propagatesUnexpectedFileSystemFailure(@TempDir Path directory) throws Exception {
        URI uri = URI.create("jar:" + directory.resolve("cookies.zip").toUri());
        Path cookie;
        try (FileSystem fs = FileSystems.newFileSystem(uri, Collections.singletonMap("create", "true"))) {
            cookie = fs.getPath("/last");
        }
        assertThrows(ClosedFileSystemException.class, () -> FilesUtil.matchesLastSecond(cookie, 0));
    }
}
