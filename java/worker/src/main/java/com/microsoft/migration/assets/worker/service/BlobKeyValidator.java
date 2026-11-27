package com.microsoft.migration.assets.worker.service;

import java.io.IOException;

final class BlobKeyValidator {
    private BlobKeyValidator() { }

    static String validate(String key) throws IOException {
        if (key == null || key.isBlank() || key.equals(".") || key.contains("..")
                || key.contains("/") || key.contains("\\") || key.indexOf('\0') >= 0
                || !key.equals(key.trim())) {
            throw new IOException("Invalid image key");
        }
        return key;
    }
}
