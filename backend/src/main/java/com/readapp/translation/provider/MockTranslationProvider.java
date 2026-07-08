package com.readapp.translation.provider;

import com.readapp.translation.model.TranslationRequest;
import com.readapp.translation.model.TranslationResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MockTranslationProvider implements TranslationProvider {

    @Override
    public String providerKey() {
        return "mock";
    }

    @Override
    public TranslationResult translate(TranslationRequest request) {
        List<String> translated = request.sourceParagraphs().stream()
                .map(paragraph -> "[MOCK-ZH] " + paragraph)
                .toList();
        int promptTokens = request.sourceParagraphs().stream()
                .mapToInt(paragraph -> Math.max(1, paragraph.length() / 4))
                .sum();
        int completionTokens = translated.stream()
                .mapToInt(paragraph -> Math.max(1, paragraph.length() / 4))
                .sum();
        return new TranslationResult(translated, promptTokens, completionTokens);
    }
}
