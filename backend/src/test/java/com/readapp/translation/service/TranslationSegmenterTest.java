package com.readapp.translation.service;

import com.readapp.document.model.DocumentMetadata;
import com.readapp.document.model.ParsedDocument;
import com.readapp.translation.model.TranslationSegment;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TranslationSegmenterTest {

    @Test
    void splitsLongChaptersByParagraphCount() {
        TranslationSegmenter segmenter = new TranslationSegmenter(2);
        ParsedDocument document = new ParsedDocument(
                new DocumentMetadata("book.txt", "txt", 100, 5, 50),
                "Book",
                List.of("Chapter 1", "One", "Two", "Three", "Chapter 2", "Four"),
                List.of(),
                List.of("Chapter 1", "Chapter 2")
        );

        List<TranslationSegment> segments = segmenter.segment(document);

        assertThat(segments).hasSize(3);
        assertThat(segments).extracting(TranslationSegment::segmentId)
                .containsExactly("seg-00001", "seg-00002", "seg-00003");
        assertThat(segments).extracting(TranslationSegment::chapterTitle)
                .containsExactly("Chapter 1", "Chapter 1", "Chapter 2");
        assertThat(segments.get(0).sourceParagraphs()).containsExactly("Chapter 1", "One");
    }

    @Test
    void filtersBlankParagraphs() {
        TranslationSegmenter segmenter = new TranslationSegmenter(8);
        ParsedDocument document = new ParsedDocument(
                new DocumentMetadata("notes.txt", "txt", 20, 3, 10),
                "Notes",
                List.of("Notes", " ", "Body")
        );

        List<TranslationSegment> segments = segmenter.segment(document);

        assertThat(segments).hasSize(1);
        assertThat(segments.get(0).sourceParagraphs()).containsExactly("Notes", "Body");
    }
}
