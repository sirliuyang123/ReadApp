package com.readapp.translation.model;

import java.util.List;

public record TranslationRequest(
        String jobId,
        String segmentId,
        int orderIndex,
        String chapterTitle,
        List<String> sourceParagraphs,
        TranslationProviderConfig providerConfig,
        TranslationOptions options
) {
    public TranslationRequest {
        sourceParagraphs = sourceParagraphs == null ? List.of() : List.copyOf(sourceParagraphs);
        providerConfig = providerConfig == null ? TranslationProviderConfig.defaults() : providerConfig;
        options = options == null ? TranslationOptions.defaults() : options;
    }
}
