package com.campus.evaluation.service;

import com.campus.evaluation.config.UploadProperties;
import com.campus.evaluation.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final List<String> ALLOWED_EXTENSIONS = List.of("pdf", "png", "jpg", "jpeg");

    private final UploadProperties properties;
    private Path root;

    public FileStorageService(UploadProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void init() {
        try {
            this.root = Paths.get(properties.getDirectory()).toAbsolutePath().normalize();
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize the upload directory", ex);
        }
    }

    public record StoredFile(String originalFileName, String storedFileName, String contentType, long sizeBytes) {
    }

    public List<StoredFile> storeAll(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        if (files.size() > properties.getMaxFiles()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "At most " + properties.getMaxFiles() + " attachments are allowed.");
        }
        List<ValidatedFile> validated = files.stream().map(this::validate).toList();
        List<StoredFile> stored = new ArrayList<>();
        try {
            for (ValidatedFile file : validated) {
                stored.add(write(file));
            }
            return stored;
        } catch (IOException ex) {
            stored.forEach(file -> deleteQuietly(file.storedFileName()));
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "A file could not be saved.");
        }
    }

    /**
     * Used by the demo-data initializer and tests, not by a public endpoint.
     */
    public StoredFile storeBytes(byte[] bytes, String originalFileName, String contentType) {
        try {
            String safeName = sanitizeName(originalFileName);
            String storedName = UUID.randomUUID() + "." + extensionOf(safeName);
            Files.copy(new java.io.ByteArrayInputStream(bytes), root.resolve(storedName),
                    StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(safeName, storedName, contentType, bytes.length);
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "A file could not be saved.");
        }
    }

    public Resource loadAsResource(String storedFileName) {
        try {
            Path path = root.resolve(storedFileName).normalize();
            if (!path.startsWith(root)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Invalid attachment path.");
            }
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "Attachment file not found.");
            }
            return resource;
        } catch (java.net.MalformedURLException ex) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Attachment file not found.");
        }
    }

    public void deleteQuietly(String storedFileName) {
        if (storedFileName == null) {
            return;
        }
        try {
            Path path = root.resolve(storedFileName).normalize();
            if (path.startsWith(root)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup only.
        }
    }

    private ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "An uploaded file is empty.");
        }
        if (file.getSize() > properties.getMaxFileSizeBytes()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Each attachment must be at most " + (properties.getMaxFileSizeBytes() / (1024 * 1024)) + " MB.");
        }
        String name = sanitizeName(file.getOriginalFilename());
        String extension = extensionOf(name);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Only PDF, PNG, JPG and JPEG attachments are supported.");
        }
        byte[] header;
        try (InputStream inputStream = file.getInputStream()) {
            header = inputStream.readNBytes(8);
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "The uploaded file could not be read.");
        }
        if (!hasValidSignature(extension, header)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "The attachment content does not match its file extension.");
        }
        String contentType = switch (extension) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            default -> "image/jpeg";
        };
        return new ValidatedFile(name, extension, contentType, file);
    }

    private StoredFile write(ValidatedFile file) throws IOException {
        String storedName = UUID.randomUUID() + "." + file.extension;
        try (InputStream inputStream = file.file.getInputStream()) {
            Files.copy(inputStream, root.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
        }
        return new StoredFile(file.originalFileName, storedName, file.contentType, file.file.getSize());
    }

    private boolean hasValidSignature(String extension, byte[] header) {
        return switch (extension) {
            case "pdf" -> header.length >= 4 && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F';
            case "png" -> header.length >= 8 && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                    && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
            case "jpg", "jpeg" -> header.length >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            default -> false;
        };
    }

    private String sanitizeName(String originalFilename) {
        String name = originalFilename == null ? "" : Paths.get(originalFilename).getFileName().toString().trim();
        if (name.isEmpty()) {
            return "attachment";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private record ValidatedFile(String originalFileName, String extension, String contentType, MultipartFile file) {
    }
}
