package com.isdox.back.service;

import com.isdox.back.config.StorageConfig;
import com.isdox.back.exception.FileStorageException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageConfig storageConfig;

    public void uploadPublicAvatar(String filename, byte[] content, String contentType) {
        log.info("Uploading avatar {} to bucket {}", filename, storageConfig.getAvatarBucket());
        
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(storageConfig.getAvatarBucket())
                    .key(filename)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            
            log.info("Successfully uploaded avatar {}", filename);
        } catch (SdkException e) {
            log.error("AWS SDK error while uploading avatar {}", filename, e);
            throw new FileStorageException("Failed to upload avatar: " + filename, e);
        }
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
            throw new FileStorageException("Failed to read document file: " + file.getOriginalFilename(), e);
        } catch (SdkException e) {
            log.error("AWS SDK error while uploading document {}", storagePath, e);
            throw new FileStorageException("Failed to upload document: " + file.getOriginalFilename(), e);
        }
    }

    public void deleteDocument(String storagePath) {
        log.info("Deleting document {} from bucket {}", storagePath, storageConfig.getDocsBucket());
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(storageConfig.getDocsBucket())
                    .key(storagePath)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("Successfully deleted document {}", storagePath);
        } catch (SdkException e) {
            log.error("AWS SDK error while deleting document {}", storagePath, e);
        } catch (Exception e) {
            log.error("Unexpected error while deleting document {}", storagePath, e);
        }
    }

    @Async("taskExecutor")
    public void deleteDocumentAsync(String storagePath) {
        deleteDocument(storagePath);
    }

    public void uploadDocumentPreview(String previewPath, byte[] content, String contentType) {
        log.info("Uploading document preview {} to bucket {}", previewPath, storageConfig.getDocsBucket());
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(storageConfig.getDocsBucket())
                    .key(previewPath)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            log.info("Successfully uploaded document preview {}", previewPath);
        } catch (SdkException e) {
            log.error("AWS SDK error while uploading document preview {}", previewPath, e);
            throw new FileStorageException("Failed to upload document preview: " + previewPath, e);
        }
    }

    public InputStream downloadDocumentStream(String storagePath) {
        log.info("Downloading document stream {} from bucket {}", storagePath, storageConfig.getDocsBucket());
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(storageConfig.getDocsBucket())
                    .key(storagePath)
                    .build();

            return s3Client.getObject(getObjectRequest, ResponseTransformer.toInputStream());
        } catch (SdkException e) {
            log.error("AWS SDK error while downloading document {}", storagePath, e);
            throw new FileStorageException("Failed to download document: " + storagePath, e);
        }
    }

    public String generatePresignedUrl(String key, Duration duration) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(storageConfig.getDocsBucket())
                    .key(key)
                    .build();

            GetObjectPresignRequest getObjectPresignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(duration)
                    .getObjectRequest(getObjectRequest)
                    .build();

            PresignedGetObjectRequest presignedGetObjectRequest = s3Presigner.presignGetObject(getObjectPresignRequest);
            return presignedGetObjectRequest.url().toString();
        } catch (SdkException e) {
            log.error("AWS SDK error while generating presigned URL for key {}", key, e);
            throw new FileStorageException("Failed to generate presigned URL for document: " + key, e);
        }
    }
}
