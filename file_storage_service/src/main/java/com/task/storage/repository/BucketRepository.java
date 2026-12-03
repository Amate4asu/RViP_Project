
package com.task.storage.repository;

import com.task.storage.entity.BucketEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BucketRepository extends JpaRepository<BucketEntity, UUID> {

    boolean existsByName(String name);

    Optional<BucketEntity> findByName(String name);

    List<BucketEntity> findAllByOrderByCreatedAtAsc();

    @Query(
            value = """
            SELECT COUNT(*)
            FROM s3_objects
            WHERE bucket_id = :bucketId
            """,
            nativeQuery = true
    )
    long countObjectsByBucketId(@Param("bucketId") UUID bucketId);
}
