package com.scs.util;

import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * Stores uploaded files on disk OUTSIDE the web application with a random
 * name, so files can only be reached through the access-checked download servlet.
 */
public final class FileStorage {

    public static final long MAX_SIZE = 10L * 1024 * 1024;  // 10 MB
    public static final Set<String> ALLOWED = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "txt", "jpg", "jpeg", "png");

    private static final Path ROOT;

    static {
        String dir = null;
        try (InputStream in = FileStorage.class.getClassLoader().getResourceAsStream("db.properties")) {
            Properties p = new Properties();
            if (in != null) { p.load(in); dir = p.getProperty("upload.dir"); }
        } catch (IOException ignored) { }
        String env = System.getenv("UPLOAD_DIR");
        if (env != null && !env.isBlank()) dir = env;
        if (dir == null || dir.isBlank()) dir = System.getProperty("user.home") + "/school-portal-uploads";
        ROOT = Paths.get(dir).toAbsolutePath().normalize();
        try { Files.createDirectories(ROOT); } catch (IOException e) {
            throw new ExceptionInInitializerError("Cannot create upload folder " + ROOT + ": " + e.getMessage());
        }
    }

    private FileStorage() { }

    /** Original file name without any client-side path, or null if no file was chosen. */
    public static String originalName(Part part) {
        if (part == null || part.getSize() == 0) return null;
        String name = part.getSubmittedFileName();
        if (name == null || name.isBlank()) return null;
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        return name.replaceAll("[\\r\\n\"]", "_");
    }

    public static String extension(String fileName) {
        int i = fileName.lastIndexOf('.');
        return i < 0 ? "" : fileName.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /** Returns an error message, or null if the file is acceptable. */
    public static String validate(Part part) {
        String name = originalName(part);
        if (name == null) return null;
        if (!ALLOWED.contains(extension(name)))
            return "File type not allowed. Allowed: " + String.join(", ", new java.util.TreeSet<>(ALLOWED)) + ".";
        if (part.getSize() > MAX_SIZE) return "File is too large (maximum 10 MB).";
        return null;
    }

    /** Saves the part and returns the random stored name. */
    public static String save(Part part) throws IOException {
        String stored = UUID.randomUUID() + "." + extension(originalName(part));
        try (InputStream in = part.getInputStream()) {
            Files.copy(in, resolve(stored), StandardCopyOption.REPLACE_EXISTING);
        }
        return stored;
    }

    public static Path resolve(String storedName) {
        Path p = ROOT.resolve(storedName).normalize();
        if (!p.startsWith(ROOT)) throw new IllegalArgumentException("Invalid file path");
        return p;
    }

    public static void delete(String storedName) {
        if (storedName == null) return;
        try { Files.deleteIfExists(resolve(storedName)); } catch (IOException ignored) { }
    }
}
