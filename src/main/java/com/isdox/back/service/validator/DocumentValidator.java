package com.isdox.back.service.validator;

import com.isdox.back.config.DocumentConfig;
import com.isdox.back.exception.BusinessValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import static com.isdox.back.util.FileUtil.getExtension;

@Component
@RequiredArgsConstructor
public class DocumentValidator {

    private final DocumentConfig documentConfig;

    public String validateAndGetFilename(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessValidationException("File must have an original filename");
        }
        return originalFilename;
    }

    public void validateExtension(String filename) {
        String extension = getExtension(filename);
        if (extension == null || documentConfig.getSupportedExtensions() == null || !documentConfig.getSupportedExtensions().contains(extension)) {
            throw new BusinessValidationException("Unsupported file format. Supported formats: " + documentConfig.getSupportedExtensions());
        }
    }
}
