package com.readapp.translation.provider;

import com.readapp.translation.model.TranslationRequest;
import com.readapp.translation.model.TranslationResult;

public class OpenAICompatibleTranslationProvider implements TranslationProvider {

    private final String providerKey;

    public OpenAICompatibleTranslationProvider(String providerKey) {
        this.providerKey = providerKey;
    }

    @Override
    public String providerKey() {
        return providerKey;
    }

    @Override
    public TranslationResult translate(TranslationRequest request) {
        throw new UnsupportedOperationException("OpenAI-compatible translation is not enabled in this build.");
    }
}
