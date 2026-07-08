package com.readapp.translation.provider;

import com.readapp.translation.model.TranslationRequest;
import com.readapp.translation.model.TranslationResult;

public interface TranslationProvider {

    String providerKey();

    TranslationResult translate(TranslationRequest request);
}
