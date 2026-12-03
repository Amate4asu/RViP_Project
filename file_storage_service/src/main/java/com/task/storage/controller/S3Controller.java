
package com.task.storage.controller;

import com.task.storage.entity.BucketEntity;
import com.task.storage.service.BucketService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
public class S3Controller {

    private static final String S3_NAMESPACE =
            "http://s3.amazonaws.com/doc/2006-03-01/";

    private final BucketService bucketService;

    public S3Controller(BucketService bucketService) {
        this.bucketService = bucketService;
    }

    @GetMapping({"", "/"})
    public ResponseEntity<String> listBuckets() {

        List<BucketEntity> buckets = bucketService.getAllBuckets();

        StringBuilder xml = new StringBuilder();

        xml.append("""
                <?xml version="1.0" encoding="UTF-8"?>
                <ListAllMyBucketsResult xmlns="%s">
                    <Owner>
                        <ID>custom-s3-owner</ID>
                        <DisplayName>Custom S3 Storage</DisplayName>
                    </Owner>
                    <Buckets>
                """.formatted(S3_NAMESPACE));

        for (BucketEntity bucket : buckets) {
            String creationDate = DateTimeFormatter.ISO_INSTANT.format(
                    bucket.getCreatedAt().toInstant()
            );

            xml.append("<Bucket>")
                    .append("<Name>")
                    .append(escapeXml(bucket.getName()))
                    .append("</Name>")
                    .append("<CreationDate>")
                    .append(creationDate)
                    .append("</CreationDate>")
                    .append("</Bucket>");
        }

        xml.append("""
                    </Buckets>
                </ListAllMyBucketsResult>
                """);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(xml.toString());
    }

    @PutMapping("/{bucket}")
    public ResponseEntity<Void> createBucket(
            @PathVariable String bucket
    ) {

        bucketService.createBucket(bucket);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Location", "/" + bucket);

        return new ResponseEntity<>(
                headers,
                HttpStatus.OK
        );
    }

    @DeleteMapping("/{bucket}")
    public ResponseEntity<Void> deleteBucket(
            @PathVariable String bucket
    ) {

        bucketService.deleteBucket(bucket);

        return ResponseEntity.noContent().build();
    }

    private String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
