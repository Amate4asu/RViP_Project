
package com.task.storage.service;

import com.task.storage.entity.BucketEntity;
import com.task.storage.exception.S3Exception;
import com.task.storage.repository.BucketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class BucketService {

    private final BucketRepository bucketRepository;

    private static final Pattern BUCKET_NAME_PATTERN =
            Pattern.compile("^[a-z0-9][a-z0-9.-]{1,61}[a-z0-9]$");

    public BucketService(BucketRepository bucketRepository) {
        this.bucketRepository = bucketRepository;
    }

    @Transactional
    public void createBucket(String bucketName) {

        validateBucketName(bucketName);

        if (bucketRepository.existsByName(bucketName)) {
            throw new S3Exception(
                    "BucketAlreadyExists",
                    "Запрашиваемое имя корзины уже используется.",
                    HttpStatus.CONFLICT,
                    "/" + bucketName
            );
        }

        bucketRepository.save(new BucketEntity(bucketName));
    }

    @Transactional(readOnly = true)
    public List<BucketEntity> getAllBuckets() {
        return bucketRepository.findAllByOrderByCreatedAtAsc();
    }

    @Transactional
    public void deleteBucket(String bucketName) {

        BucketEntity bucket = bucketRepository.findByName(bucketName)
                .orElseThrow(() -> new S3Exception(
                        "NoSuchBucket",
                        "Указанный бакет не существует.",
                        HttpStatus.NOT_FOUND,
                        "/" + bucketName
                ));

        long objectCount =
                bucketRepository.countObjectsByBucketId(bucket.getId());

        if (objectCount > 0) {
            throw new S3Exception(
                    "BucketNotEmpty",
                    "Бакет, который вы попытались удалить, не пуст.",
                    HttpStatus.CONFLICT,
                    "/" + bucketName
            );
        }

        bucketRepository.delete(bucket);
    }

    private void validateBucketName(String bucketName) {

        if (bucketName == null
                || !BUCKET_NAME_PATTERN.matcher(bucketName).matches()
                || bucketName.length() < 3
                || bucketName.length() > 63
                || bucketName.contains("..")
                || bucketName.contains(".-")
                || bucketName.contains("-.")
                || isIpAddress(bucketName)
                || bucketName.startsWith("xn--")
                || bucketName.startsWith("sthree-")
                || bucketName.startsWith("amzn_s3_demo_")
                || bucketName.endsWith("-s3alias")
                || bucketName.endsWith("--ol-s3")
                || bucketName.endsWith(".mrap")
                || bucketName.endsWith("--x-s3")
                || bucketName.endsWith("--table-s3")) {

            throw new S3Exception(
                    "InvalidBucketName",
                    "Указанный бакет недействителен.",
                    HttpStatus.BAD_REQUEST,
                    "/" + (bucketName == null ? "" : bucketName)
            );
        }
    }

    private boolean isIpAddress(String value) {
        return value.matches(
                "^(\\d{1,3}\\.){3}\\d{1,3}$"
        );
    }

    @Transactional(readOnly = true)
    public BucketEntity getBucket(String bucketName) {
        return bucketRepository.findByName(bucketName)
                .orElseThrow(() -> new S3Exception(
                        "NoSuchBucket",
                        "Указанный бакет не существует.",
                        HttpStatus.NOT_FOUND,
                        "/" + bucketName
                ));
    }
}
