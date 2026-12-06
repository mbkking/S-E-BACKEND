// Implementation locale de stockage objet du module M10.
package com.ong.se.document.application;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class LocalObjectStorageService implements ObjectStorageService {
    private final Path root;
    public LocalObjectStorageService(@Value("${app.storage.root:storage/documents}") String root) { this.root = Path.of(root).toAbsolutePath().normalize(); }
    @Override
    public void store(String key, InputStream content, long size) throws Exception {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("storage key invalide");
        Files.createDirectories(target.getParent());
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
    }
    @Override
    public InputStream load(String key) throws Exception {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("storage key invalide");
        return Files.newInputStream(target);
    }

    @Override
    public void delete(String key) throws Exception {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("storage key invalide");
        Files.deleteIfExists(target);
    }

    @Override
    public long append(String key, InputStream content) throws Exception {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("storage key invalide");
        Files.createDirectories(target.getParent());
        try (var out = Files.newOutputStream(target, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)) {
            content.transferTo(out);
        }
        return Files.size(target);
    }

    @Override
    public long size(String key) throws Exception {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("storage key invalide");
        return Files.exists(target) ? Files.size(target) : 0L;
    }

    @Override
    public boolean exists(String key) throws Exception {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("storage key invalide");
        return Files.exists(target);
    }
}
