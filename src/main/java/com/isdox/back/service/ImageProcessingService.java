package com.isdox.back.service;

import com.isdox.back.config.AvatarConfig;
import com.isdox.back.exception.BusinessValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageProcessingService {

    private final AvatarConfig avatarConfig;

    public void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("Image file cannot be empty");
        }

        if (file.getContentType() == null || !avatarConfig.getAllowedContentTypes().contains(file.getContentType())) {
            throw new BusinessValidationException("Invalid file type.");
        }

        if (file.getSize() > avatarConfig.getMaxFileSize()) {
            throw new BusinessValidationException("File size exceeds maximum limit");
        }
    }

    public byte[] processImageAsThumbnail(MultipartFile file) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        Thumbnails.of(file.getInputStream())
                .size(256, 256)
                .outputFormat("jpg")
                .outputQuality(0.8)
                .toOutputStream(outputStream);

        return outputStream.toByteArray();
    }
}
