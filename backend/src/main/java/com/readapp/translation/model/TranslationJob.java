package com.readapp.translation.model;

import com.readapp.document.model.DocumentMetadata;

import java.time.Instant;
import java.util.List;

public record TranslationJob(
        String jobId,
        DocumentMetadata source,
        String title,
        TranslationJobStatus status,
        int progress,
        TranslationProviderConfig providerConfig,
        TranslationOptions options,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt,
        List<TranslationSegment> segments
) {
    public TranslationJob {
        status = status == null ? TranslationJobStatus.PENDING : status;
        progress = Math.max(0, Math.min(progress, 100));
        providerConfig = providerConfig == null ? TranslationProviderConfig.defaults() : providerConfig;
        options = options == null ? TranslationOptions.defaults() : options;
        createdAt = createdAt == null ? Instant.now() : createdAt;
        updatedAt = updatedAt == null ? createdAt : updatedAt;
        segments = segments == null ? List.of() : List.copyOf(segments);
    }
}
