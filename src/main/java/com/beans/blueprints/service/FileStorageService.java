package com.beans.blueprints.service;

import com.beans.blueprints.config.StorageProperties;
import com.beans.blueprints.exception.BadRequestException;
import com.beans.blueprints.exception.ResourceNotFoundException;
import com.beans.blueprints.exception.StorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Everything that touches the disk lives here, so the rest of the app never builds a file path.
 * Security ideas: (1) allow-list of content types, (2) the stored name is a server-generated UUID,
 * the client's file name never reaches the file system (no path traversal, no collisions),
 * (3) the resolved path is checked to stay inside the upload directory.
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    /** Allowed content type -> extension we write. The extension comes from here, not from the client. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg",
            "video/mp4", "mp4",
            "video/webm", "webm");

    private final Path root;

    public FileStorageService(StorageProperties properties) {
        this.root = Path.of(properties.getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new StorageException("Cannot create upload directory " + root, e);
        }
    }

    /** What the caller needs to create the Media row after the bytes are on disk. */
    public record StoredFile(String storedFileName, String originalFileName, String contentType, long size) {
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("error.file.empty");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BadRequestException("error.file.unsupportedType", contentType);
        }

        String storedName = UUID.randomUUID() + "." + extension;
        Path target = resolveInsideRoot(storedName);

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        } catch (IOException e) {
            throw new StorageException("Failed to store file " + storedName, e);
        }

        return new StoredFile(storedName, cleanOriginalName(file.getOriginalFilename()), contentType, file.getSize());
    }

    public Resource load(String storedFileName) {
        Path path = resolveInsideRoot(storedFileName);
        if (!Files.isReadable(path)) {
            throw new ResourceNotFoundException("error.file.missing");
        }
        return new FileSystemResource(path);
    }

    public void delete(String storedFileName) {
        try {
            Files.deleteIfExists(resolveInsideRoot(storedFileName));
        } catch (IOException | RuntimeException e) {
            // Best effort: an orphaned file is harmless, a failed cleanup must not break the request.
            log.warn("Could not delete stored file {}: {}", storedFileName, e.getClass().getSimpleName());
        }
    }

    /**
     * The file was written before the DB transaction finished. If that transaction rolls back,
     * remove the file again so the disk and the database do not drift apart.
     */
    public void deleteIfTransactionRollsBack(String storedFileName) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    delete(storedFileName);
                }
            }
        });
    }

    /** Only delete files once the DB delete is really committed. */
    public void deleteAfterCommit(Collection<String> storedFileNames) {
        List<String> names = List.copyOf(storedFileNames);
        if (names.isEmpty()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                names.forEach(FileStorageService.this::delete);
            }
        });
    }

    private Path resolveInsideRoot(String name) {
        Path resolved = root.resolve(name).normalize();
        if (!resolved.startsWith(root)) {
            throw new BadRequestException("error.file.invalidName");
        }
        return resolved;
    }

    /** Keep only the last path segment and a sane length; this name is for display only. */
    private String cleanOriginalName(String original) {
        if (original == null || original.isBlank()) {
            return "unnamed";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        if (name.isEmpty()) {
            return "unnamed";
        }
        return name.length() > 255 ? name.substring(0, 255) : name;
    }
}
