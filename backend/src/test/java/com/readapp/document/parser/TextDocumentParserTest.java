package com.readapp.document.parser;

import com.readapp.document.model.ParsedDocument;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class TextDocumentParserTest {

    private final TextDocumentParser parser = new TextDocumentParser();

    @Test
    void parseTxtIntoParagraphs() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.txt",
                "text/plain",
                "第一章\n\n这里是正文。\n第二段。".getBytes(StandardCharsets.UTF_8)
        );

        ParsedDocument document = parser.parse(file);

        assertThat(document.title()).isEqualTo("第一章");
        assertThat(document.paragraphs()).hasSize(3);
        assertThat(document.metadata().characterCount()).isGreaterThan(0);
    }
}
