package com.readapp.document.model;

public record SupportedFormat(
        String extension,
        String displayName,
        String category
) {
}
