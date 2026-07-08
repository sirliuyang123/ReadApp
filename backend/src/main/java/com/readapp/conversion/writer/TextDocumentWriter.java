package com.readapp.conversion.writer;

import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.document.model.ParsedDocument;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextDocumentWriter implements DocumentWriter {

    @Override
    public TargetFormat targetFormat() {
        return TargetFormat.TXT;
    }

    @Override
    public ConversionResult write(ParsedDocument document, ConversionOptions options) {
        List<String> sections = new ArrayList<>();
        sections.add(document.title());
        sections.add("字体：" + options.fontFamily());
        sections.add("字号：" + options.fontSize());
        sections.add("保留图片：" + yesNo(options.keepImages()));
        sections.add("智能分页：" + yesNo(options.smartPageBreaks()));
        if (options.generateToc()) {
            sections.add("目录：" + document.title());
        }
        sections.addAll(document.paragraphs());

        String separator = options.smartPageBreaks()
                ? System.lineSeparator() + System.lineSeparator() + "--- page break ---" + System.lineSeparator() + System.lineSeparator()
                : System.lineSeparator() + System.lineSeparator();
        String content = String.join(separator, sections);
        return new ConversionResult(
                outputName(document, targetFormat()),
                targetFormat(),
                targetFormat().mimeType(),
                content,
                document.metadata()
        );
    }

    private static String outputName(ParsedDocument document, TargetFormat targetFormat) {
        return FilenameUtils.getBaseName(document.metadata().fileName()) + "." + targetFormat.extension();
    }

    private static String yesNo(boolean value) {
        return value ? "是" : "否";
    }
}
