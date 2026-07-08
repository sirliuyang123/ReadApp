package com.readapp.translation.controller;

import com.readapp.common.api.ApiResponse;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.translation.model.TranslationJob;
import com.readapp.translation.model.TranslationJobCreateRequest;
import com.readapp.translation.model.TranslationJobSummary;
import com.readapp.translation.model.TranslationSegment;
import com.readapp.translation.service.TranslationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/translations")
public class TranslationController {

    private final TranslationService translationService;

    public TranslationController(TranslationService translationService) {
        this.translationService = translationService;
    }

    @PostMapping("/jobs")
    public ApiResponse<TranslationJob> createJob(
            @RequestPart("file") MultipartFile file,
            @RequestPart(value = "request", required = false) TranslationJobCreateRequest request
    ) {
        return ApiResponse.ok(translationService.create(file, request));
    }

    @GetMapping("/jobs")
    public ApiResponse<List<TranslationJobSummary>> listJobs() {
        return ApiResponse.ok(translationService.list());
    }

    @GetMapping("/jobs/{jobId}")
    public ApiResponse<TranslationJob> getJob(@PathVariable String jobId) {
        return ApiResponse.ok(translationService.get(jobId));
    }

    @PostMapping("/jobs/{jobId}/cancel")
    public ApiResponse<TranslationJob> cancelJob(@PathVariable String jobId) {
        return ApiResponse.ok(translationService.cancel(jobId));
    }

    @GetMapping("/jobs/{jobId}/segments")
    public ApiResponse<List<TranslationSegment>> getSegments(@PathVariable String jobId) {
        return ApiResponse.ok(translationService.segments(jobId));
    }

    @PostMapping("/jobs/{jobId}/export/epub")
    public ApiResponse<ConversionResult> exportEpub(@PathVariable String jobId) {
        return ApiResponse.ok(translationService.exportEpub(jobId));
    }
}
