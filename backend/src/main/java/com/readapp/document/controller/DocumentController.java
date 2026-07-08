package com.readapp.document.controller;

import com.readapp.common.api.ApiResponse;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.model.SupportedFormat;
import com.readapp.document.service.DocumentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/formats")
    public ApiResponse<List<SupportedFormat>> supportedFormats() {
        return ApiResponse.ok(documentService.supportedFormats());
    }

    @PostMapping("/parse")
    public ApiResponse<ParsedDocument> parse(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(documentService.parse(file));
    }
}
