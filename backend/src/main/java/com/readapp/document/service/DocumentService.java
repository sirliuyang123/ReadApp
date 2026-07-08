package com.readapp.document.service;

import com.readapp.common.exception.BusinessException;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.model.SupportedFormat;
import com.readapp.document.parser.DocumentParser;
import com.readapp.document.parser.DocumentParserRegistry;
import org.apache.commons.io.FilenameUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class DocumentService {

    private static final Logger log = LogManager.getLogger(DocumentService.class);

    private final DocumentParserRegistry parserRegistry;

    public DocumentService(DocumentParserRegistry parserRegistry) {
        this.parserRegistry = parserRegistry;
    }

    public List<SupportedFormat> supportedFormats() {
        return parserRegistry.supportedFormats();
    }

    public ParsedDocument parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please upload a document to parse.");
        }

        String fileName = file.getOriginalFilename();
        String extension = FilenameUtils.getExtension(fileName);
        log.info("Parsing document started: fileName={}, extension={}, size={} bytes", fileName, extension, file.getSize());

        try {
            DocumentParser parser = parserRegistry.findParser(file);
            ParsedDocument document = parser.parse(file);
            log.info(
                    "Parsing document completed: fileName={}, title={}, paragraphs={}, pages={}, characters={}",
                    fileName,
                    document.title(),
                    document.metadata().paragraphCount(),
                    document.metadata().pageCount(),
                    document.metadata().characterCount()
            );
            return document;
        } catch (IOException exception) {
            log.error("Document parse failed: fileName={}, extension={}, size={} bytes", fileName, extension, file.getSize(), exception);
            throw new BusinessException("Document parse failed: " + exception.getMessage());
        } catch (RuntimeException exception) {
            log.error("Unexpected document parse failure: fileName={}, extension={}, size={} bytes", fileName, extension, file.getSize(), exception);
            throw exception;
        }
    }
}
