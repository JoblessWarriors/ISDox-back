package com.isdox.back.util;

import lombok.experimental.UtilityClass;

import java.util.Locale;

@UtilityClass
public class FileUtil {

    public static String getExtension(String filename) {
        if (filename == null) return null;
        int dotIndex = filename.lastIndexOf(".");
        return dotIndex > 0 ? filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT) : null;
    }
}

