package com.scs.util;

import jakarta.servlet.http.Part;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** UT-FS: upload validation and safe storage. */
class FileStorageTest {

    /** Minimal fake upload. */
    static Part part(String name, byte[] data) {
        return new Part() {
            public InputStream getInputStream() { return new ByteArrayInputStream(data); }
            public String getContentType() { return "application/octet-stream"; }
            public String getName() { return "file"; }
            public String getSubmittedFileName() { return name; }
            public long getSize() { return data.length; }
            public void write(String f) { }
            public void delete() { }
            public String getHeader(String h) { return null; }
            public Collection<String> getHeaders(String h) { return List.of(); }
            public Collection<String> getHeaderNames() { return List.of(); }
        };
    }

    @Test @DisplayName("UT-FS-01 Client path is stripped from the file name")
    void stripsPath() {
        assertEquals("notes.pdf", FileStorage.originalName(part("C:\\Users\\x\\notes.pdf", new byte[]{1})));
        assertEquals("a.png", FileStorage.originalName(part("../../etc/a.png", new byte[]{1})));
    }

    @Test @DisplayName("UT-FS-02 Empty upload means no file")
    void emptyIsNoFile() { assertNull(FileStorage.originalName(part("x.pdf", new byte[0]))); }

    @Test @DisplayName("UT-FS-03 Allowed extensions accepted, others rejected")
    void extensions() {
        assertNull(FileStorage.validate(part("Notes.PDF", new byte[]{1})));
        assertNull(FileStorage.validate(part("photo.jpeg", new byte[]{1})));
        assertNotNull(FileStorage.validate(part("virus.exe", new byte[]{1})));
        assertNotNull(FileStorage.validate(part("page.jsp", new byte[]{1})));
    }

    @Test @DisplayName("UT-FS-04 Files over 10 MB rejected")
    void tooLarge() {
        assertNotNull(FileStorage.validate(part("big.pdf", new byte[(int) FileStorage.MAX_SIZE + 1])));
    }

    @Test @DisplayName("UT-FS-05 Saved under a random name and can be deleted")
    void saveAndDelete() throws Exception {
        String stored = FileStorage.save(part("report.txt", "hello".getBytes()));
        assertTrue(stored.matches("[0-9a-f-]{36}\\.txt"));
        assertEquals("hello", Files.readString(FileStorage.resolve(stored)));
        FileStorage.delete(stored);
        assertFalse(Files.exists(FileStorage.resolve(stored)));
    }

    @Test @DisplayName("UT-FS-06 Path traversal in stored name is refused")
    void traversal() { assertThrows(IllegalArgumentException.class, () -> FileStorage.resolve("../../etc/passwd")); }
}
