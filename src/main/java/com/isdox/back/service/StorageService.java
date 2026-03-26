package com.isdox.back.service;

import com.isdox.back.config.StorageConfig;
import com.isdox.back.exception.FileStorageException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;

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

    public void uploadDocument(String storagePath, MultipartFile file) {
        log.info("Uploading document {} to bucket {}", storagePath, storageConfig.getDocsBucket());
        
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(storageConfig.getDocsBucket())
                    .key(storagePath)
                    .contentType(file.getContentType())
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            
            log.info("Successfully uploaded document {}", storagePath);
        } catch (IOException e) {
            log.error("Failed to read file input stream for document {}", storagePath, e);
            throw new FileStorageException("Failed to upload document: " + file.getOriginalFilename(), e);
        }
    }

    public void uploadDocumentBytes(String storagePath, byte[] content, String contentType) {
        log.info("Uploading document bytes {} to bucket {}", storagePath, storageConfig.getDocsBucket());

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(storageConfig.getDocsBucket())
                .key(storagePath)
                .contentType(contentType)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));

        log.info("Successfully uploaded document bytes {}", storagePath);
    }
}