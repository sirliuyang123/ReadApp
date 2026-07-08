package com.readapp.document.parser;

import com.readapp.document.model.ParsedDocument;
import com.readapp.document.model.SupportedFormat;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;

public interface DocumentParser {

    Set<SupportedFormat> supportedFormats();

    ParsedDocument parse(MultipartFile file) throws IOException;
}
