package com.readapp.translation.model;

public record TranslationJobCreateRequest(
        TranslationProviderConfig providerConfig,
        TranslationOptions options
) {
    public TranslationProviderConfig safeProviderConfig() {
        return providerConfig == null ? TranslationProviderConfig.defaults() : providerConfig;
    }

    public TranslationOptions safeOptions() {
        return options == null ? TranslationOptions.defaults() : options;
    }
}
