package com.readapp.document.parser;

import com.readapp.document.model.DocumentMetadata;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.model.SupportedFormat;
import org.apache.commons.io.FilenameUtils;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Component
public class DocxDocumentParser implements DocumentParser {

    @Override
    public Set<SupportedFormat> supportedFormats() {
        return Set.of(new SupportedFormat("docx", "Word 文档", "word"));
    }

    @Override
    public ParsedDocument parse(MultipartFile file) throws IOException {
        try (XWPFDocument document = new XWPFDocument(file.getInputStream())) {
            List<String> paragraphs = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText().trim())
                    .filter(text -> !text.isBlank())
                    .toList();
            return new ParsedDocument(
                    metadata(file, paragraphs),
                    guessTitle(file.getOriginalFilename(), paragraphs),
                    paragraphs
            );
        }
    }

    private static DocumentMetadata metadata(MultipartFile file, List<String> paragraphs) {
        int characters = paragraphs.stream().mapToInt(String::length).sum();
        return new DocumentMetadata(
                file.getOriginalFilename(),
                FilenameUtils.getExtension(file.getOriginalFilename()),
                file.getSize(),
                paragraphs.size(),
                characters
        );
    }

    private static String guessTitle(String fileName, List<String> paragraphs) {
        if (!paragraphs.isEmpty() && paragraphs.get(0).length() <= 80) {
            return paragraphs.get(0);
        }
        return FilenameUtils.getBaseName(fileName);
    }
}
