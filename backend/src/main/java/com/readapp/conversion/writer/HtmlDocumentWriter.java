package com.readapp.conversion.writer;

import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.document.model.ParsedDocument;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

@Component
public class HtmlDocumentWriter implements DocumentWriter {

    @Override
    public TargetFormat targetFormat() {
        return TargetFormat.HTML;
    }

    @Override
    public ConversionResult write(ParsedDocument document, ConversionOptions options) {
        String toc = options.generateToc() ? buildToc(document) : "";
        String body = MarkdownHtmlRenderer.renderBlocks(document.paragraphs(), options.smartPageBreaks());
        String imageNote = options.keepImages()
                ? "<p class=\"image-note\">图片处理：保留原文图片占位和说明。</p>"
                : "";
        String html = """
                <!doctype html>
                <html lang="zh-CN">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>%s</title>
                  <style>
                    body { margin: 0; color: #1c2b3d; background: #f7fbff; }
                    main { max-width: 720px; margin: 40px auto; font-family: %s; font-size: %dpx; line-height: 1.8; }
                    nav { margin: 0 0 28px; padding: 16px 20px; border: 1px solid #dce9f7; background: #fff; }
                    ul, ol { margin: 0 0 1em 1.5em; padding-left: 1.2em; }
                    li { margin: 0.2em 0; }
                    blockquote { margin: 0 0 1em; padding-left: 1em; border-left: 3px solid #d7e4ef; color: #42576d; }
                    pre { white-space: pre-wrap; background: #f4f7fb; padding: 0.75em; border-radius: 4px; }
                    code { font-family: Consolas, "SFMono-Regular", monospace; }
                    .numbered-item strong { display: inline-block; min-width: 2.5em; }
                    .keep { break-inside: avoid; page-break-inside: avoid; }
                    .image-note { color: #6f8197; border-left: 3px solid #58b7a0; padding-left: 12px; }
                  </style>
                </head>
                <body>
                  <main>
                    <h1>%s</h1>
                    %s
                    %s
                    %s
                  </main>
                </body>
                </html>
                """.formatted(
                HtmlUtils.htmlEscape(document.title()),
                sanitizeFontFamily(options.fontFamily()),
                options.fontSize(),
                HtmlUtils.htmlEscape(document.title()),
                toc,
                imageNote,
                body
        );
        return new ConversionResult(
                outputName(document, targetFormat()),
                targetFormat(),
                targetFormat().mimeType(),
                html,
                document.metadata()
        );
    }

    private static String outputName(ParsedDocument document, TargetFormat targetFormat) {
        return FilenameUtils.getBaseName(document.metadata().fileName()) + "." + targetFormat.extension();
    }

    private static String buildToc(ParsedDocument document) {
        return """
                <nav>
                  <strong>目录</strong>
                  <ol>
                    <li>%s</li>
                  </ol>
                </nav>
                """.formatted(HtmlUtils.htmlEscape(document.title()));
    }

    private static String sanitizeFontFamily(String fontFamily) {
        if (fontFamily == null || fontFamily.isBlank()) {
            return "\"Microsoft YaHei\", sans-serif";
        }
        return fontFamily.replaceAll("[<>;{}]", "");
    }
}
