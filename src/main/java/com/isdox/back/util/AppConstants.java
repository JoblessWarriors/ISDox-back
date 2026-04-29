package com.isdox.back.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AppConstants {
    public static final String IMAGE_JPEG_VALUE = "image/jpeg";
    public static final String FILE_EXTENSION_JPG = ".jpg";
    public static final String URL_SEPARATOR = "/";

    public static final String ANONYMIZED_PREFIX = "ANONYMIZED_";
    public static final String DELETED_USER_EMAIL_DOMAIN = "@deleted.isdox.com";
    public static final String DELETED_VALUE = "DELETED";

    public static final String EXT_PDF = "pdf";
    public static final String EXT_DOCX = "docx";
    public static final String EXT_JPG = "jpg";
    public static final String EXT_JPEG = "jpeg";
    public static final String EXT_PNG = "png";
    public static final String EXT_WEBP = "webp";
    public static final String EXT_BMP = "bmp";
    public static final String EXT_TIFF = "tiff";

    public static final List<String> PREVIEWABLE_IMAGE_EXTENSIONS = List.of(EXT_JPG, EXT_JPEG, EXT_PNG, EXT_WEBP, EXT_BMP, EXT_TIFF);

    public static final String META_KEY_NAME = "nume";
}
