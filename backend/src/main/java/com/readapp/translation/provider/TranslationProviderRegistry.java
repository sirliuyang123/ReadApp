package com.readapp.translation.provider;

import com.readapp.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class TranslationProviderRegistry {

    private final Map<String, TranslationProvider> providers;

    public TranslationProviderRegistry(List<TranslationProvider> providers) {
        this.providers = providers.stream()
                .collect(Collectors.toUnmodifiableMap(TranslationProvider::providerKey, Function.identity()));
    }

    public TranslationProvider find(String providerKey) {
        TranslationProvider provider = providers.get(providerKey);
        if (provider == null) {
            throw new BusinessException("Unsupported translation provider: " + providerKey);
        }
        return provider;
    }

    public List<String> supportedProviders() {
        return providers.keySet().stream().sorted().toList();
    }
}
