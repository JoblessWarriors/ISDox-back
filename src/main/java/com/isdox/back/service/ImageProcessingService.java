package com.isdox.back.service;

import com.isdox.back.config.AvatarConfig;
import com.isdox.back.exception.BusinessValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.docx4j.Docx4J;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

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
        return processWithSubsampling(file, 256, 0.8f);
    }

    public byte[] generateImagePreview(MultipartFile file) throws IOException {
        return processWithSubsampling(file, 1600, 1.0f);
    }

    private byte[] processWithSubsampling(MultipartFile file, int targetSize, float quality) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try (InputStream inputStream = file.getInputStream();
             ImageInputStream imageInputStream = ImageIO.createImageInputStream(inputStream)) {

            if (imageInputStream == null) {
                throw new BusinessValidationException("Failed to process image: Unsupported or invalid image format");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInputStream);
            if (!readers.hasNext()) {
                throw new BusinessValidationException("Unsupported image format");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInputStream);
                
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                int maxDimension = Math.max(width, height);

                ImageReadParam param = reader.getDefaultReadParam();
                
                int subsampling = 1;
                while (maxDimension / (subsampling * 2) > targetSize * 2) {
                    subsampling *= 2;
                }
                
                if (subsampling > 1) {
                    param.setSourceSubsampling(subsampling, subsampling, 0, 0);
                    log.debug("Subsampling image with factor {}. Original: {}x{}, Target approx: {}x{}", 
                             subsampling, width, height, width/subsampling, height/subsampling);
                }

                BufferedImage subsampledImage = reader.read(0, param);

                Thumbnails.of(subsampledImage)
                        .size(targetSize, targetSize)
                        .outputFormat("jpg")
                        .outputQuality(quality)
                        .toOutputStream(outputStream);
                        
                subsampledImage.flush();
            } finally {
                reader.dispose();
            }
        }

        return outputStream.toByteArray();
    }

    public byte[] generatePdfPreview(MultipartFile file) throws IOException {
        return generatePdfPreviewFromBytes(file.getBytes());
    }

    public byte[] generateDocxPreview(MultipartFile file) throws Exception {
        try (InputStream inputStream = file.getInputStream()) {
            WordprocessingMLPackage wordMLPackage = Docx4J.load(inputStream);
            ByteArrayOutputStream pdfOutputStream = new ByteArrayOutputStream();
            
            Docx4J.toPDF(wordMLPackage, pdfOutputStream);
            
            return generatePdfPreviewFromBytes(pdfOutputStream.toByteArray());
        }
    }

    private byte[] generatePdfPreviewFromBytes(byte[] pdfBytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            BufferedImage bim = pdfRenderer.renderImageWithDPI(0, 300);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            Thumbnails.of(bim)
                    .size(1600, 1600)
                    .outputFormat("jpg")
                    .outputQuality(1.0)
                    .toOutputStream(outputStream);

            return outputStream.toByteArray();
        }
    }
}
