package com.isdox.back.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AppConstants {
    public static final String IMAGE_JPEG_VALUE = "image/jpeg";
    public static final String FILE_EXTENSION_JPG = ".jpg";
    public static final String URL_SEPARATOR = "/";

    public static final String ANONYMIZED_PREFIX = "ANONYMIZED_";
    public static final String DELETED_USER_EMAIL_DOMAIN = "@deleted.isdox.com";
    public static final String DELETED_VALUE = "DELETED";
}
