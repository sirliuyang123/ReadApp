package com.readapp.translation.model;

public record TranslationProviderConfig(
        String provider,
        String model,
        double temperature,
        int maxContextTokens,
        int concurrency,
        int retryCount
) {
    public TranslationProviderConfig {
        provider = isBlank(provider) ? "mock" : provider.trim();
        model = isBlank(model) ? "mock-translation-v1" : model.trim();
        temperature = clamp(temperature, 0.0, 2.0);
        maxContextTokens = maxContextTokens <= 0 ? 8000 : maxContextTokens;
        concurrency = Math.max(1, Math.min(concurrency <= 0 ? 1 : concurrency, 8));
        retryCount = Math.max(0, Math.min(retryCount, 5));
    }

    public static TranslationProviderConfig defaults() {
        return new TranslationProviderConfig("mock", "mock-translation-v1", 0.2, 8000, 1, 2);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static double clamp(double value, double min, double max) {
        if (Double.isNaN(value)) {
            return min;
        }
        return Math.max(min, Math.min(value, max));
    }
}
