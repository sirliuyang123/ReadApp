package com.readapp.document.model;

import java.util.Map;

public record DocumentMetadata(
        String fileName,
        String extension,
        long size,
        int paragraphCount,
        int characterCount,
        int pageCount,
        Map<String, String> properties
) {
    public DocumentMetadata(String fileName, String extension, long size, int paragraphCount, int characterCount) {
        this(fileName, extension, size, paragraphCount, characterCount, 0, Map.of());
    }

    public DocumentMetadata {
        properties = properties == null ? Map.of() : Map.copyOf(properties);
    }
}
