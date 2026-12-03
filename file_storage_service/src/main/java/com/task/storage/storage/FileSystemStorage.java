
package com.task.storage.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class FileSystemStorage {

    private final Path storageDirectory;

    public FileSystemStorage(
            @Value("${file.storage.directory}") String directory
    ) {
        this.storageDirectory = Path.of(directory)
                .toAbsolutePath()
                .normalize()
                .resolve("objects")
                .normalize();
    }

    public StoredFile save(InputStream inputStream) throws IOException {

        try {
            Files.createDirectories(storageDirectory);

            String storageName = UUID.randomUUID().toString();
            Path target = storageDirectory.resolve(storageName);
            Path temporary = Files.createTempFile(
                    storageDirectory,
                    "upload-",
                    ".tmp"
            );

            MessageDigest digest = MessageDigest.getInstance("MD5");

            try {
                try (InputStream digestStream =
                             new DigestInputStream(inputStream, digest);
                     OutputStream outputStream =
                             Files.newOutputStream(temporary)) {

                    digestStream.transferTo(outputStream);
                }

                try {
                    Files.move(
                            temporary,
                            target,
                            StandardCopyOption.ATOMIC_MOVE
                    );
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temporary, target);
                }

                long size = Files.size(target);

                String etag = HexFormat.of().formatHex(digest.digest());

                return new StoredFile(
                        storageName,
                        size,
                        etag
                );

            } catch (Exception exception) {
                Files.deleteIfExists(temporary);
                Files.deleteIfExists(target);
                throw exception;
            }

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Алгоритм MD5 недоступен",
                    exception
            );
        }
    }

    public Path getPath(String storageName) {

        if (storageName == null
                || !storageName.matches("[a-f0-9-]{36}")) {
            throw new IllegalArgumentException(
                    "Недопустимый идентификатор внутреннего хранилища"
            );
        }

        Path path = storageDirectory.resolve(storageName).normalize();

        if (!path.startsWith(storageDirectory)) {
            throw new IllegalArgumentException(
                    "Недопустимый путь к хранилищу"
            );
        }

        return path;
    }

    public void delete(String storageName) throws IOException {
        Files.deleteIfExists(getPath(storageName));
    }

    public boolean exists(String storageName) {
        return Files.exists(getPath(storageName));
    }

    public record StoredFile(
            String storagePath,
            long size,
            String etag
    ) {
    }
}
