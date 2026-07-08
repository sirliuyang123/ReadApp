package com.readapp.document.parser;

import com.readapp.document.model.ParsedDocument;
import com.readapp.document.ocr.PdfOcrService;
import com.readapp.document.service.DocumentNormalizeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PdfDocumentParserTest {

    @Test
    void parsesUscisStudyGuideWhenLocalFixtureExists() throws Exception {
        Path pdf = Path.of("D:", "Study", "Corp", "ReadApp", "Book", "USCIS-2025-Civics-Test-Study-Guide.pdf");
        if (!Files.exists(pdf)) {
            pdf = Path.of("..", "Book", "USCIS-2025-Civics-Test-Study-Guide.pdf").normalize();
        }
        assumeTrue(Files.exists(pdf), "Local USCIS PDF fixture is not available");

        DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
        PdfDocumentParser parser = new PdfDocumentParser(
                new DocumentNormalizeService(),
                beanFactory.getBeanProvider(PdfOcrService.class)
        );
        MockMultipartFile file = new MockMultipartFile(
                "file",
                pdf.getFileName().toString(),
                "application/pdf",
                Files.readAllBytes(pdf)
        );

        ParsedDocument document = parser.parse(file);

        assertThat(document.metadata().pageCount()).isGreaterThan(0);
        assertThat(document.paragraphs()).isNotEmpty();
        assertThat(document.metadata().characterCount()).isGreaterThan(0);
    }
}
