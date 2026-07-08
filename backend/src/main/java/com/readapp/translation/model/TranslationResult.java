package com.readapp.translation.model;

import java.util.List;

public record TranslationResult(
        List<String> translatedParagraphs,
        int promptTokens,
        int completionTokens
) {
    public TranslationResult {
        translatedParagraphs = translatedParagraphs == null ? List.of() : List.copyOf(translatedParagraphs);
        promptTokens = Math.max(0, promptTokens);
        completionTokens = Math.max(0, completionTokens);
    }
}
