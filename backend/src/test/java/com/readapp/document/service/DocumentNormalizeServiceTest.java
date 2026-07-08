package com.readapp.document.service;

import com.readapp.document.service.DocumentNormalizeService.PageText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentNormalizeServiceTest {

    private final DocumentNormalizeService service = new DocumentNormalizeService();

    @Test
    void normalizesPdfLineBreaksMarginsAndHyphenation() {
        var normalized = service.normalizePdfPages(
                List.of(
                        new PageText(1, "Book Header\nChapter 1\nA trans-\nlation example continues\non the next line.\n• First answer\n• Second answer\n1 of 2\nexample.gov/footer"),
                        new PageText(2, "Book Header\n108. What is preserved?\n• Markdown bullets\n• Numbered prompts\n2 of 2\nexample.gov/footer")
                ),
                "Fallback Title"
        );

        assertThat(normalized.title()).isEqualTo("Chapter 1");
        assertThat(normalized.paragraphs()).contains("A translation example continues on the next line.");
        assertThat(normalized.paragraphs()).contains("• First answer", "• Second answer", "108. What is preserved?");
        assertThat(normalized.paragraphs()).doesNotContain("Book Header", "1 of 2", "2 of 2", "example.gov/footer");
        assertThat(normalized.tableOfContents()).contains("Chapter 1");
        assertThat(normalized.pageParagraphs()).hasSize(2);
    }
}
