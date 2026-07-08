package com.readapp.document.model;

import java.util.List;

public record DocumentPage(
        int pageNumber,
        String title,
        List<String> paragraphs
) {
    public DocumentPage {
        paragraphs = paragraphs == null ? List.of() : List.copyOf(paragraphs);
    }
}
