package com.readapp.translation.model;

import java.util.List;
import java.util.Map;

public record TranslationOptions(
        TranslationOutputMode outputMode,
        TranslationStyle style,
        boolean keepSourceText,
        List<String> glossary,
        List<String> protectedTerms,
        Map<String, String> namingRules
) {
    public TranslationOptions {
        outputMode = outputMode == null ? TranslationOutputMode.CHINESE_ONLY : outputMode;
        style = style == null ? TranslationStyle.PLAIN : style;
        glossary = glossary == null ? List.of() : List.copyOf(glossary);
        protectedTerms = protectedTerms == null ? List.of() : List.copyOf(protectedTerms);
        namingRules = namingRules == null ? Map.of() : Map.copyOf(namingRules);
    }

    public static TranslationOptions defaults() {
        return new TranslationOptions(
                TranslationOutputMode.CHINESE_ONLY,
                TranslationStyle.PLAIN,
                false,
                List.of(),
                List.of(),
                Map.of()
        );
    }
}
