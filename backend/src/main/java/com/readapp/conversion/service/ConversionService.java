package com.readapp.conversion.service;

import com.readapp.common.exception.BusinessException;
import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.conversion.writer.DocumentWriterRegistry;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class ConversionService {

    private final DocumentService documentService;
    private final DocumentWriterRegistry writerRegistry;

    public ConversionService(DocumentService documentService, DocumentWriterRegistry writerRegistry) {
        this.documentService = documentService;
        this.writerRegistry = writerRegistry;
    }

    public List<TargetFormat> supportedTargetFormats() {
        return writerRegistry.supportedFormats();
    }

    public ConversionResult convert(MultipartFile file, String targetFormat, ConversionOptions options) {
        TargetFormat format = parseTargetFormat(targetFormat);
        ParsedDocument document = documentService.parse(file);
        ConversionOptions safeOptions = options == null ? ConversionOptions.defaults() : options;
        return writerRegistry.findWriter(format).write(document, safeOptions);
    }

    private static TargetFormat parseTargetFormat(String targetFormat) {
        try {
            return TargetFormat.from(targetFormat);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(exception.getMessage());
        }
    }
}
