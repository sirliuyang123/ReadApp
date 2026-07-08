package com.readapp.conversion.writer;

import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.document.model.ParsedDocument;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
public class EpubDocumentWriter implements DocumentWriter {

    @Override
    public TargetFormat targetFormat() {
        return TargetFormat.EPUB;
    }

    @Override
    public ConversionResult write(ParsedDocument document, ConversionOptions options) {
        try {
            byte[] epub = buildEpub(document, options);
            return new ConversionResult(
                    outputName(document),
                    targetFormat(),
                    targetFormat().mimeType(),
                    Base64.getEncoder().encodeToString(epub),
                    "base64",
                    document.metadata()
            );
        } catch (IOException error) {
            throw new IllegalStateException("EPUB 文件生成失败", error);
        }
    }

    private static byte[] buildEpub(ParsedDocument document, ConversionOptions options) throws IOException {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            writeStored(zip, "mimetype", "application/epub+zip".getBytes(StandardCharsets.US_ASCII));
            writeDeflated(zip, "META-INF/container.xml", containerXml());
            writeDeflated(zip, "OEBPS/content.opf", packageDocument(document, options));
            writeDeflated(zip, "OEBPS/nav.xhtml", navigationDocument(document, options));
            writeDeflated(zip, "OEBPS/chapter-1.xhtml", chapterDocument(document, options));
            zip.finish();
            return output.toByteArray();
        }
    }

    private static void writeStored(ZipOutputStream zip, String name, byte[] content) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(content);
        ZipEntry entry = new ZipEntry(name);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(content.length);
        entry.setCompressedSize(content.length);
        entry.setCrc(crc.getValue());
        zip.putNextEntry(entry);
        zip.write(content);
        zip.closeEntry();
    }

    private static void writeDeflated(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String containerXml() {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """;
    }

    private static String packageDocument(ParsedDocument document, ConversionOptions options) {
        String title = HtmlUtils.htmlEscape(document.title());
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="book-id">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="book-id">urn:uuid:%s</dc:identifier>
                    <dc:title>%s</dc:title>
                    <dc:language>zh-CN</dc:language>
                    <meta property="dcterms:modified">2026-05-20T00:00:00Z</meta>
                  </metadata>
                  <manifest>
                    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                    <item id="chapter-1" href="chapter-1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine>
                    <itemref idref="chapter-1"/>
                  </spine>
                </package>
                """.formatted(
                UUID.randomUUID(),
                title
        );
    }

    private static String navigationDocument(ParsedDocument document, ConversionOptions options) {
        String toc = options.generateToc()
                ? "<ol><li><a href=\"chapter-1.xhtml\">" + HtmlUtils.htmlEscape(document.title()) + "</a></li></ol>"
                : "<ol><li><a href=\"chapter-1.xhtml\">正文</a></li></ol>";
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html>
                <html xmlns="http://www.w3.org/1999/xhtml" lang="zh-CN">
                <head><title>目录</title></head>
                <body>
                  <nav epub:type="toc" xmlns:epub="http://www.idpf.org/2007/ops">
                    <h1>目录</h1>
                    %s
                  </nav>
                </body>
                </html>
                """.formatted(toc);
    }

    private static String chapterDocument(ParsedDocument document, ConversionOptions options) {
        StringBuilder body = new StringBuilder();
        if (options.keepImages()) {
            body.append("<p class=\"image-note\">图片处理：保留原文图片占位和说明。</p>\n");
        }
        body.append(MarkdownHtmlRenderer.renderBlocks(document.paragraphs(), options.smartPageBreaks()));
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html>
                <html xmlns="http://www.w3.org/1999/xhtml" lang="zh-CN">
                <head>
                  <title>%s</title>
                  <style>
                    body { color: #1c2b3d; font-family: %s; font-size: %dpx; line-height: 1.8; }
                    h1 { line-height: 1.25; }
                    p { margin: 0 0 1em; }
                    ul, ol { margin: 0 0 1em 1.5em; padding-left: 1.2em; }
                    li { margin: 0.2em 0; }
                    blockquote { margin: 0 0 1em; padding-left: 1em; border-left: 3px solid #d7e4ef; color: #42576d; }
                    pre { white-space: pre-wrap; background: #f4f7fb; padding: 0.75em; border-radius: 4px; }
                    code { font-family: Consolas, "SFMono-Regular", monospace; }
                    .numbered-item strong { display: inline-block; min-width: 2.5em; }
                    .keep { break-inside: avoid; page-break-inside: avoid; }
                    .image-note { color: #6f8197; border-left: 3px solid #58b7a0; padding-left: .75em; }
                  </style>
                </head>
                <body>
                  <h1>%s</h1>
                  %s
                </body>
                </html>
                """.formatted(
                HtmlUtils.htmlEscape(document.title()),
                sanitizeFontFamily(options.fontFamily()),
                options.fontSize(),
                HtmlUtils.htmlEscape(document.title()),
                body
        );
    }

    private static String outputName(ParsedDocument document) {
        return FilenameUtils.getBaseName(document.metadata().fileName()) + "." + TargetFormat.EPUB.extension();
    }

    private static String sanitizeFontFamily(String fontFamily) {
        if (fontFamily == null || fontFamily.isBlank()) {
            return "\"Microsoft YaHei\", sans-serif";
        }
        return fontFamily.replaceAll("[<>;{}]", "");
    }
}
