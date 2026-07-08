package com.readapp.conversion.writer;

import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.document.model.DocumentMetadata;
import com.readapp.document.model.ParsedDocument;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;

class EpubDocumentWriterTest {

    private final EpubDocumentWriter writer = new EpubDocumentWriter();

    @Test
    void writesCompatibleEpubPackage() throws Exception {
        ParsedDocument document = new ParsedDocument(
                new DocumentMetadata("sample.txt", "txt", 42, 3, 64),
                "Sample Book",
                List.of("108. What is preserved?", "• Markdown bullets", "• Numbered prompts")
        );

        ConversionResult result = writer.write(document, ConversionOptions.defaults());

        assertThat(result.outputFileName()).isEqualTo("sample.epub");
        assertThat(result.targetFormat()).isEqualTo(TargetFormat.EPUB);
        assertThat(result.mimeType()).isEqualTo("application/epub+zip");
        assertThat(result.contentEncoding()).isEqualTo("base64");

        byte[] epub = Base64.getDecoder().decode(result.content());
        int mimetypeContentOffset = 30 + "mimetype".length();
        assertThat(new String(epub, mimetypeContentOffset, "application/epub+zip".length(), StandardCharsets.US_ASCII))
                .isEqualTo("application/epub+zip");

        Map<String, String> entries = unzip(epub);
        assertThat(entries).containsKeys(
                "mimetype",
                "META-INF/container.xml",
                "OEBPS/content.opf",
                "OEBPS/nav.xhtml",
                "OEBPS/chapter-1.xhtml"
        );
        assertThat(entries.get("mimetype")).isEqualTo("application/epub+zip");
        assertThat(entries.get("META-INF/container.xml")).contains("OEBPS/content.opf");
        assertThat(entries.get("OEBPS/content.opf")).contains("version=\"3.0\"", "properties=\"nav\"");
        assertThat(entries.get("OEBPS/chapter-1.xhtml"))
                .contains("Sample Book", "class=\"numbered-item", "<ul", "<li>Markdown bullets</li>");
    }

    private static Map<String, String> unzip(byte[] epub) throws Exception {
        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(epub), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entries;
    }
}
