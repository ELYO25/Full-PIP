package jwt.gestion.utilisateur.util;

import jwt.gestion.utilisateur.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path rootDir;

    public FileStorageService(@Value("${app.storage.upload-dir:uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create upload directory: " + this.rootDir, e);
        }
    }

    public StoredFile store(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) throw new BadRequestException("file is required");

        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        if (original.contains("..")) throw new BadRequestException("Invalid filename");

        String ext = "";
        int idx = original.lastIndexOf('.');
        if (idx >= 0 && idx < original.length() - 1) ext = original.substring(idx);

        String safeName = UUID.randomUUID() + ext;

        Path folder = rootDir.resolve(subFolder == null ? "" : subFolder).normalize();
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create subfolder: " + folder, e);
        }

        Path target = folder.resolve(safeName).normalize();
        if (!target.startsWith(rootDir)) throw new BadRequestException("Invalid storage path");

        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Cannot store file", e);
        }

        return new StoredFile(
                safeName,
                original,
                file.getContentType(),
                file.getSize(),
                rootDir.relativize(target).toString().replace("\\", "/")
        );
    }

    public Resource loadAsResource(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) throw new BadRequestException("Invalid file path");

        Path file = rootDir.resolve(relativePath).normalize();
        if (!file.startsWith(rootDir)) throw new BadRequestException("Invalid file path");

        Resource res = new FileSystemResource(file);
        if (!res.exists()) throw new BadRequestException("File not found on disk");
        return res;
    }

    public void delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return;

        Path file = rootDir.resolve(relativePath).normalize();
        if (!file.startsWith(rootDir)) return;

        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
        }
    }

    public record StoredFile(
            String storedName,
            String originalName,
            String contentType,
            long size,
            String relativePath
    ) {}
}