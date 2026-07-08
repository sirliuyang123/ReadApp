package com.readapp.translation.model;

import java.util.List;

public record TranslationSegment(
        String segmentId,
        int orderIndex,
        String chapterTitle,
        List<String> sourceParagraphs,
        List<String> translatedParagraphs,
        TranslationSegmentStatus status,
        int retryCount,
        String errorMessage
) {
    public TranslationSegment {
        sourceParagraphs = sourceParagraphs == null ? List.of() : List.copyOf(sourceParagraphs);
        translatedParagraphs = translatedParagraphs == null ? List.of() : List.copyOf(translatedParagraphs);
        status = status == null ? TranslationSegmentStatus.PENDING : status;
        retryCount = Math.max(0, retryCount);
    }
}
