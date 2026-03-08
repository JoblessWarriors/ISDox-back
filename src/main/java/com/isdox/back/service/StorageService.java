package com.isdox.back.service;

import com.isdox.back.config.StorageConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
@RequiredArgsConstructor
@Slf4j
public class StorageService {

    private final S3Client s3Client;
    private final StorageConfig storageConfig;

    public void uploadPublicAvatar(String filename, byte[] content, String contentType) {
        log.info("Uploading avatar {} to bucket {}", filename, storageConfig.getAvatarBucket());
        
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(storageConfig.getAvatarBucket())
                .key(filename)
                .contentType(contentType)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
        
        log.info("Successfully uploaded avatar {}", filename);
    }
}