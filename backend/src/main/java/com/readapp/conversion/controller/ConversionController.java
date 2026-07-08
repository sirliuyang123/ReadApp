package com.readapp.conversion.controller;

import com.readapp.common.api.ApiResponse;
import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.model.TargetFormat;
import com.readapp.conversion.service.ConversionService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/conversions")
public class ConversionController {

    private final ConversionService conversionService;

    public ConversionController(ConversionService conversionService) {
        this.conversionService = conversionService;
    }

    @GetMapping("/formats")
    public ApiResponse<List<TargetFormat>> supportedTargetFormats() {
        return ApiResponse.ok(conversionService.supportedTargetFormats());
    }

    @PostMapping
    public ApiResponse<ConversionResult> convert(
            @RequestPart("file") MultipartFile file,
            @RequestPart("targetFormat") @NotBlank String targetFormat,
            @RequestPart(value = "options", required = false) ConversionOptions options
    ) {
        return ApiResponse.ok(conversionService.convert(file, targetFormat, options));
    }
}
