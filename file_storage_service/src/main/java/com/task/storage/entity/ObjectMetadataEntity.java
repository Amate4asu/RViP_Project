
package com.task.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "s3_objects",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_s3_objects_bucket_key",
                        columnNames = {"bucket_id", "object_key"}
                )
        }
)
public class ObjectMetadataEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bucket_id", nullable = false)
    private BucketEntity bucket;

    @Column(name = "object_key", nullable = false, length = 1024)
    private String objectKey;

    @Column(name = "storage_path", nullable = false, unique = true, length = 1024)
    private String storagePath;

    @Column(name = "content_type", length = 255)
    private String contentType;

    @Column(name = "object_size", nullable = false)
    private long objectSize;

    @Column(name = "etag", length = 128)
    private String etag;

    @Column(name = "last_modified", nullable = false)
    private OffsetDateTime lastModified;

    protected ObjectMetadataEntity() {
    }

    public ObjectMetadataEntity(
            BucketEntity bucket,
            String objectKey,
            String storagePath,
            String contentType,
            long objectSize,
            String etag
    ) {
        this.id = UUID.randomUUID();
        this.bucket = bucket;
        this.objectKey = objectKey;
        this.storagePath = storagePath;
        this.contentType = contentType;
        this.objectSize = objectSize;
        this.etag = etag;
        this.lastModified = OffsetDateTime.now();
    }

    public void update(
            String storagePath,
            String contentType,
            long objectSize,
            String etag
    ) {
        this.storagePath = storagePath;
        this.contentType = contentType;
        this.objectSize = objectSize;
        this.etag = etag;
        this.lastModified = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public BucketEntity getBucket() {
        return bucket;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public String getContentType() {
        return contentType;
    }

    public long getObjectSize() {
        return objectSize;
    }

    public String getEtag() {
        return etag;
    }

    public OffsetDateTime getLastModified() {
        return lastModified;
    }
}
