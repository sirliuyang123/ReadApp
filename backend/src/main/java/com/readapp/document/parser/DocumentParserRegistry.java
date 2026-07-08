package com.readapp.document.parser;

import com.readapp.common.exception.BusinessException;
import com.readapp.document.model.SupportedFormat;
import org.apache.commons.io.FilenameUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DocumentParserRegistry {

    private final Map<String, DocumentParser> parsers;

    public DocumentParserRegistry(List<DocumentParser> documentParsers) {
        this.parsers = documentParsers.stream()
                .flatMap(parser -> parser.supportedFormats().stream()
                        .map(format -> Map.entry(normalize(format.extension()), parser)))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue, keepFirst()));
    }

    public DocumentParser findParser(MultipartFile file) {
        String extension = normalize(FilenameUtils.getExtension(file.getOriginalFilename()));
        DocumentParser parser = parsers.get(extension);
        if (parser == null) {
            throw new BusinessException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "暂不支持该文件格式：" + extension);
        }
        return parser;
    }

    public List<SupportedFormat> supportedFormats() {
        return parsers.keySet().stream()
                .sorted()
                .map(extension -> parsers.get(extension).supportedFormats().stream()
                        .filter(format -> normalize(format.extension()).equals(extension))
                        .findFirst()
                        .orElseThrow())
                .sorted(Comparator.comparing(SupportedFormat::extension))
                .toList();
    }

    private static String normalize(String extension) {
        return extension == null ? "" : extension.toLowerCase(Locale.ROOT).replace(".", "").trim();
    }

    private static <T> java.util.function.BinaryOperator<T> keepFirst() {
        return (left, right) -> left;
    }
}
