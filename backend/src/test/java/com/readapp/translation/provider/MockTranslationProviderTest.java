package com.readapp.translation.provider;

import com.readapp.translation.model.TranslationProviderConfig;
import com.readapp.translation.model.TranslationRequest;
import com.readapp.translation.model.TranslationResult;
import com.readapp.translation.model.TranslationOptions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MockTranslationProviderTest {

    @Test
    void returnsOneTranslatedParagraphPerSourceParagraph() {
        MockTranslationProvider provider = new MockTranslationProvider();

        TranslationResult result = provider.translate(new TranslationRequest(
                "job-1",
                "seg-1",
                0,
                "Chapter 1",
                List.of("Hello", "World"),
                TranslationProviderConfig.defaults(),
                TranslationOptions.defaults()
        ));

        assertThat(result.translatedParagraphs())
                .containsExactly("[MOCK-ZH] Hello", "[MOCK-ZH] World");
        assertThat(result.promptTokens()).isGreaterThan(0);
        assertThat(result.completionTokens()).isGreaterThan(0);
    }
}
