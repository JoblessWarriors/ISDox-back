package com.isdox.back.service;

import com.isdox.back.config.AvatarConfig;
import com.isdox.back.config.StorageConfig;
import com.isdox.back.domain.User;
import com.isdox.back.dto.AvatarResponseDTO;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import static com.isdox.back.util.AppConstants.FILE_EXTENSION_JPG;
import static com.isdox.back.util.AppConstants.IMAGE_JPEG_VALUE;
import static com.isdox.back.util.AppConstants.URL_SEPARATOR;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final StorageService storageService;
    private final StorageConfig storageConfig;
    private final AvatarConfig avatarConfig;

    @Transactional
    public AvatarResponseDTO uploadAvatar(UUID userId, MultipartFile file) {
        log.info("Starting avatar upload for user: {}", userId);

        validateImage(file);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        try {
            byte[] processedImage = processImage(file);
            String filename = userId + FILE_EXTENSION_JPG;
            
            storageService.uploadPublicAvatar(filename, processedImage, IMAGE_JPEG_VALUE);

            String avatarUrl = storageConfig.getAvatarPublicUrl() + URL_SEPARATOR + filename;
            user.setProfileImageUrl(avatarUrl);
            userRepository.save(user);

            log.info("Successfully updated avatar for user: {}", userId);
            
            return new AvatarResponseDTO(avatarUrl);
            
        } catch (IOException e) {
            log.error("Failed to process image for user: {}", userId, e);
            throw new BusinessValidationException("Failed to process image file");
        }
    }

    private void validateImage(MultipartFile file) {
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

    private byte[] processImage(MultipartFile file) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        Thumbnails.of(file.getInputStream())
                .size(256, 256)
                .outputFormat("jpg")
                .outputQuality(0.8)
                .toOutputStream(outputStream);

        return outputStream.toByteArray();
    }
}
