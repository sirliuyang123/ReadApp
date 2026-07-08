package com.readapp.conversion.model;

import com.readapp.document.model.DocumentMetadata;

public record ConversionResult(
        String outputFileName,
        TargetFormat targetFormat,
        String mimeType,
        String content,
        String contentEncoding,
        DocumentMetadata source
) {
    public ConversionResult(
            String outputFileName,
            TargetFormat targetFormat,
            String mimeType,
            String content,
            DocumentMetadata source
    ) {
        this(outputFileName, targetFormat, mimeType, content, null, source);
    }
}
