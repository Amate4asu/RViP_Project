
package com.task.storage.repository;

import com.task.storage.entity.ObjectMetadataEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ObjectMetadataRepository
        extends JpaRepository<ObjectMetadataEntity, UUID> {

    Optional<ObjectMetadataEntity> findByBucketIdAndObjectKey(
            UUID bucketId,
            String objectKey
    );

    Page<ObjectMetadataEntity> findByBucketIdAndObjectKeyStartingWith(
            UUID bucketId,
            String prefix,
            Pageable pageable
    );

    boolean existsByBucketIdAndObjectKey(
            UUID bucketId,
            String objectKey
    );
}
