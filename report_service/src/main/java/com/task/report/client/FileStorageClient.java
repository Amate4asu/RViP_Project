
package com.task.report.client;

import com.task.report.dto.FileStorageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Component
public class FileStorageClient {

    private final RestTemplate restTemplate;
    private final String fileStorageUrl;

    public FileStorageClient(
            RestTemplate restTemplate,
            @Value("${file.storage.service.url}") String fileStorageUrl
    ) {
        this.restTemplate = restTemplate;
        this.fileStorageUrl = fileStorageUrl;
    }

    public FileStorageResponse uploadCsv(String fileName, byte[] fileContent) {

        ByteArrayResource fileResource = new ByteArrayResource(fileContent) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };

        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.parseMediaType("text/csv"));

        HttpEntity<ByteArrayResource> fileEntity =
                new HttpEntity<>(fileResource, fileHeaders);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileEntity);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> request =
                new HttpEntity<>(body, headers);

        return restTemplate.postForObject(
                fileStorageUrl + "/api/v1/files",
                request,
                FileStorageResponse.class
        );
    }
}
