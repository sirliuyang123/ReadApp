package com.readapp.conversion.model;

import java.util.Arrays;

public enum TargetFormat {
    EPUB("application/epub+zip", "epub"),
    TXT("text/plain", "txt"),
    HTML("text/html", "html");

    private final String mimeType;
    private final String extension;

    TargetFormat(String mimeType, String extension) {
        this.mimeType = mimeType;
        this.extension = extension;
    }

    public String mimeType() {
        return mimeType;
    }

    public String extension() {
        return extension;
    }

    public static TargetFormat from(String value) {
        return Arrays.stream(values())
                .filter(format -> format.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("不支持的目标格式：" + value));
    }
}
