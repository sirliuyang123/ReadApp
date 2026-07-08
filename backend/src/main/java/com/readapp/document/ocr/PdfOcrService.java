package com.readapp.document.ocr;

import com.readapp.document.service.DocumentNormalizeService.PageText;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public interface PdfOcrService {

    Optional<List<PageText>> extractText(MultipartFile file) throws IOException;
}
