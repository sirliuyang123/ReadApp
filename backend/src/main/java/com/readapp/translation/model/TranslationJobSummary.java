package com.readapp.translation.model;

import java.time.Instant;

public record TranslationJobSummary(
        String jobId,
        String title,
        String fileName,
        TranslationJobStatus status,
        int progress,
        int segmentCount,
        Instant createdAt,
        Instant updatedAt,
        String errorMessage
) {
    public static TranslationJobSummary from(TranslationJob job) {
        return new TranslationJobSummary(
                job.jobId(),
                job.title(),
                job.source() == null ? "" : job.source().fileName(),
                job.status(),
                job.progress(),
                job.segments().size(),
                job.createdAt(),
                job.updatedAt(),
                job.errorMessage()
        );
    }
}
