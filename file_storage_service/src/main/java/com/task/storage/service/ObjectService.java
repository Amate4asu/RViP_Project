
package com.task.storage.service;

import com.task.storage.entity.BucketEntity;
import com.task.storage.entity.ObjectMetadataEntity;
import com.task.storage.exception.S3Exception;
import com.task.storage.repository.ObjectMetadataRepository;
import com.task.storage.storage.FileSystemStorage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;

@Service
public class ObjectService {

    private final BucketService bucketService;
    private final ObjectMetadataRepository objectRepository;
    private final FileSystemStorage fileStorage;

    public ObjectService(
            BucketService bucketService,
            ObjectMetadataRepository objectRepository,
            FileSystemStorage fileStorage
    ) {
        this.bucketService = bucketService;
        this.objectRepository = objectRepository;
        this.fileStorage = fileStorage;
    }

    @Transactional
    public ObjectMetadataEntity upload(
            String bucketName,
            String objectKey,
            InputStream inputStream,
            String contentType
    ) throws IOException {

        validateObjectKey(objectKey);

        BucketEntity bucket = bucketService.getBucket(bucketName);

        FileSystemStorage.StoredFile storedFile =
                fileStorage.save(inputStream);

        ObjectMetadataEntity existing = objectRepository
                .findByBucketIdAndObjectKey(
                        bucket.getId(),
                        objectKey
                )
                .orElse(null);

        String oldStoragePath = null;

        ObjectMetadataEntity metadata;

        if (existing != null) {
            oldStoragePath = existing.getStoragePath();

            existing.update(
                    storedFile.storagePath(),
                    normalizeContentType(contentType),
                    storedFile.size(),
                    storedFile.etag()
            );

            metadata = objectRepository.save(existing);

        } else {
            metadata = new ObjectMetadataEntity(
                    bucket,
                    objectKey,
                    storedFile.storagePath(),
                    normalizeContentType(contentType),
                    storedFile.size(),
                    storedFile.etag()
            );

            metadata = objectRepository.save(metadata);
        }

        if (oldStoragePath != null) {
            fileStorage.delete(oldStoragePath);
        }

        return metadata;
    }

    @Transactional(readOnly = true)
    public ObjectMetadataEntity get(
            String bucketName,
            String objectKey
    ) {
        BucketEntity bucket = bucketService.getBucket(bucketName);

        return objectRepository.findByBucketIdAndObjectKey(
                bucket.getId(),
                objectKey
        ).orElseThrow(() -> new S3Exception(
                "NoSuchKey",
                "Указанный ключ не существует.",
                HttpStatus.NOT_FOUND,
                "/" + bucketName + "/" + objectKey
        ));
    }


    @Transactional
    public void delete(String bucketName, String objectKey)
            throws IOException {

        BucketEntity bucket = bucketService.getBucket(bucketName);

        ObjectMetadataEntity metadata = objectRepository
                .findByBucketIdAndObjectKey(
                        bucket.getId(),
                        objectKey
                )
                .orElse(null);

        if (metadata == null) {
            return;
        }

        fileStorage.delete(metadata.getStoragePath());

        objectRepository.delete(metadata);
    }


    @Transactional(readOnly = true)
    public Path getFilePath(
            String bucketName,
            String objectKey
    ) {
        ObjectMetadataEntity metadata = get(bucketName, objectKey);

        Path path = fileStorage.getPath(metadata.getStoragePath());

        if (!fileStorage.exists(metadata.getStoragePath())) {
            throw new S3Exception(
                    "NoSuchKey",
                    "Данные объекта не удалось найти.",
                    HttpStatus.NOT_FOUND,
                    "/" + bucketName + "/" + objectKey
            );
        }

        return path;
    }

    @Transactional(readOnly = true)
    public ObjectPage list(
            String bucketName,
            String prefix,
            int maxKeys,
            String continuationToken
    ) {
        if (maxKeys < 0 || maxKeys > 1000) {
            throw new S3Exception(
                    "InvalidArgument",
                    "Значение max-keys должно быть в диапазоне от 0 до 1000.",
                    HttpStatus.BAD_REQUEST,
                    "/" + bucketName
            );
        }

        BucketEntity bucket = bucketService.getBucket(bucketName);

        int pageNumber = decodeToken(continuationToken);

        Page<ObjectMetadataEntity> page =
                objectRepository.findByBucketIdAndObjectKeyStartingWith(
                        bucket.getId(),
                        prefix == null ? "" : prefix,
                        PageRequest.of(
                                pageNumber,
                                Math.max(maxKeys, 1),
                                Sort.by(
                                        Sort.Direction.ASC,
                                        "objectKey"
                                )
                        )
                );

        List<ObjectMetadataEntity> objects = page.getContent();

        boolean truncated = page.hasNext() && maxKeys > 0;

        String nextToken = truncated
                ? Integer.toString(pageNumber + 1)
                : null;

        return new ObjectPage(
                objects,
                truncated,
                nextToken
        );
    }

    private int decodeToken(String token) {
        if (token == null || token.isBlank()) {
            return 0;
        }

        try {
            int value = Integer.parseInt(token);

            if (value < 0) {
                throw new NumberFormatException();
            }

            return value;

        } catch (NumberFormatException exception) {
            throw new S3Exception(
                    "InvalidArgument",
                    "Токен продолжения недействителен.",
                    HttpStatus.BAD_REQUEST,
                    null
            );
        }
    }

    private void validateObjectKey(String objectKey) {
        if (objectKey == null
                || objectKey.isBlank()
                || objectKey.length() > 1024) {

            throw new S3Exception(
                    "InvalidArgument",
                    "Ключ объекта должен содержать от 1 до 1024 символов.",
                    HttpStatus.BAD_REQUEST,
                    null
            );
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "application/octet-stream";
        }

        return contentType;
    }

    public record ObjectPage(
            List<ObjectMetadataEntity> objects,
            boolean truncated,
            String nextToken
    ) {
    }
}
