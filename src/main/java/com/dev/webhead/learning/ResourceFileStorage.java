package com.dev.webhead.learning;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class ResourceFileStorage {
    private static final byte[] PDF_HEADER = {'%', 'P', 'D', 'F', '-'};

    private final Path directory;
    private final long maxBytes;

    public ResourceFileStorage(@Value("${app.resources.storage-directory:./uploads/resources}") String directory,
                               @Value("${app.resources.max-pdf-size:20MB}") org.springframework.util.unit.DataSize maxSize) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        this.maxBytes = maxSize.toBytes();
    }

    public String storePdf(MultipartFile file) {
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PDF file is required");
        if (file.getSize() > maxBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "PDF exceeds the 20 MB limit");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(PDF_HEADER.length);
            if (!java.util.Arrays.equals(header, PDF_HEADER)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is not a valid PDF");
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read uploaded PDF", ex);
        }

        String fileKey = UUID.randomUUID() + ".pdf";
        try (InputStream input = file.getInputStream()) {
            Files.createDirectories(directory);
            Files.copy(input, resolve(fileKey));
            return fileKey;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store uploaded PDF", ex);
        }
    }

    public Path resolve(String fileKey) {
        if (fileKey == null || !fileKey.matches("[0-9a-fA-F-]{36}\\.pdf")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        }
        Path resolved = directory.resolve(fileKey).normalize();
        if (!resolved.getParent().equals(directory)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        }
        return resolved;
    }

    public void delete(String fileKey) {
        try {
            Files.deleteIfExists(resolve(fileKey));
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to remove resource file", ex);
        }
    }
}
