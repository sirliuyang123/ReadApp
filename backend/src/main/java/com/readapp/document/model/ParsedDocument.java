package com.readapp.document.model;

import java.util.List;

public record ParsedDocument(
        DocumentMetadata metadata,
        String title,
        List<String> paragraphs,
        List<DocumentPage> pages,
        List<String> tableOfContents
) {
    public ParsedDocument(DocumentMetadata metadata, String title, List<String> paragraphs) {
        this(metadata, title, paragraphs, List.of(), List.of());
    }

    public ParsedDocument {
        paragraphs = paragraphs == null ? List.of() : List.copyOf(paragraphs);
        pages = pages == null ? List.of() : List.copyOf(pages);
        tableOfContents = tableOfContents == null ? List.of() : List.copyOf(tableOfContents);
    }
}
