package com.readapp.translation.service;

import com.readapp.common.exception.BusinessException;
import com.readapp.conversion.model.ConversionOptions;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.writer.EpubDocumentWriter;
import com.readapp.document.model.DocumentMetadata;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.service.DocumentService;
import com.readapp.translation.model.TranslationJob;
import com.readapp.translation.model.TranslationJobCreateRequest;
import com.readapp.translation.model.TranslationJobStatus;
import com.readapp.translation.model.TranslationJobSummary;
import com.readapp.translation.model.TranslationOutputMode;
import com.readapp.translation.model.TranslationProviderConfig;
import com.readapp.translation.model.TranslationRequest;
import com.readapp.translation.model.TranslationResult;
import com.readapp.translation.model.TranslationSegment;
import com.readapp.translation.model.TranslationSegmentStatus;
import com.readapp.translation.model.TranslationOptions;
import com.readapp.translation.provider.TranslationProvider;
import com.readapp.translation.provider.TranslationProviderRegistry;
import com.readapp.translation.repository.TranslationJobRepository;
import jakarta.annotation.PostConstruct;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class TranslationService {

    private final DocumentService documentService;
    private final TranslationSegmenter segmenter;
    private final TranslationJobRepository repository;
    private final TranslationProviderRegistry providerRegistry;
    private final TaskExecutor taskExecutor;
    private final EpubDocumentWriter epubDocumentWriter;

    public TranslationService(
            DocumentService documentService,
            TranslationSegmenter segmenter,
            TranslationJobRepository repository,
            TranslationProviderRegistry providerRegistry,
            @Qualifier("translationTaskExecutor") TaskExecutor taskExecutor,
            EpubDocumentWriter epubDocumentWriter
    ) {
        this.documentService = documentService;
        this.segmenter = segmenter;
        this.repository = repository;
        this.providerRegistry = providerRegistry;
        this.taskExecutor = taskExecutor;
        this.epubDocumentWriter = epubDocumentWriter;
    }

    @PostConstruct
    public void markInterruptedJobs() {
        repository.findAll().stream()
                .filter(job -> job.status() == TranslationJobStatus.PENDING || job.status() == TranslationJobStatus.RUNNING)
                .forEach(job -> repository.save(withStatus(
                        job,
                        TranslationJobStatus.FAILED,
                        "Translation job was interrupted by backend restart."
                )));
    }

    public TranslationJob create(MultipartFile file, TranslationJobCreateRequest request) {
        ParsedDocument document = documentService.parse(file);
        List<TranslationSegment> segments = segmenter.segment(document);
        if (segments.isEmpty()) {
            throw new BusinessException("No translatable paragraphs found.");
        }

        TranslationProviderConfig providerConfig = request == null
                ? TranslationProviderConfig.defaults()
                : request.safeProviderConfig();
        TranslationOptions options = request == null
                ? TranslationOptions.defaults()
                : request.safeOptions();
        TranslationJob job = new TranslationJob(
                UUID.randomUUID().toString(),
                document.metadata(),
                document.title(),
                TranslationJobStatus.PENDING,
                0,
                providerConfig,
                options,
                null,
                Instant.now(),
                Instant.now(),
                segments
        );
        repository.save(job);
        taskExecutor.execute(() -> runJob(job.jobId()));
        return job;
    }

    public List<TranslationJobSummary> list() {
        return repository.findAll().stream()
                .map(TranslationJobSummary::from)
                .toList();
    }

    public TranslationJob get(String jobId) {
        return repository.findById(jobId)
                .orElseThrow(() -> new BusinessException("Translation job not found: " + jobId));
    }

    public List<TranslationSegment> segments(String jobId) {
        return get(jobId).segments().stream()
                .sorted(Comparator.comparingInt(TranslationSegment::orderIndex))
                .toList();
    }

    public TranslationJob cancel(String jobId) {
        TranslationJob job = get(jobId);
        if (job.status() == TranslationJobStatus.COMPLETED || job.status() == TranslationJobStatus.FAILED) {
            return job;
        }
        TranslationJob cancelled = new TranslationJob(
                job.jobId(),
                job.source(),
                job.title(),
                TranslationJobStatus.CANCELLED,
                job.progress(),
                job.providerConfig(),
                job.options(),
                "Translation job was cancelled.",
                job.createdAt(),
                Instant.now(),
                job.segments().stream().map(segment -> switch (segment.status()) {
                    case COMPLETED, FAILED -> segment;
                    case PENDING, RUNNING, CANCELLED -> withSegmentStatus(
                            segment,
                            TranslationSegmentStatus.CANCELLED,
                            segment.retryCount(),
                            "Translation job was cancelled.",
                            segment.translatedParagraphs()
                    );
                }).toList()
        );
        return repository.save(cancelled);
    }

    public ConversionResult exportEpub(String jobId) {
        TranslationJob job = get(jobId);
        if (job.status() != TranslationJobStatus.COMPLETED) {
            throw new BusinessException("Only completed translation jobs can be exported.");
        }
        List<String> paragraphs = translatedParagraphs(job);
        int characters = paragraphs.stream().mapToInt(String::length).sum();
        DocumentMetadata source = job.source();
        DocumentMetadata translatedMetadata = new DocumentMetadata(
                translatedFileName(source.fileName()),
                source.extension(),
                source.size(),
                paragraphs.size(),
                characters,
                source.pageCount(),
                source.properties()
        );
        ParsedDocument translatedDocument = new ParsedDocument(
                translatedMetadata,
                job.title() + " - Chinese",
                paragraphs
        );
        return epubDocumentWriter.write(translatedDocument, ConversionOptions.defaults());
    }

    private void runJob(String jobId) {
        try {
            TranslationJob job = get(jobId);
            TranslationProvider provider = providerRegistry.find(job.providerConfig().provider());
            job = repository.save(withStatus(job, TranslationJobStatus.RUNNING, null));

            for (TranslationSegment segment : job.segments()) {
                TranslationJob latest = get(jobId);
                if (latest.status() == TranslationJobStatus.CANCELLED) {
                    return;
                }
                if (segment.status() == TranslationSegmentStatus.COMPLETED) {
                    continue;
                }
                latest = saveSegment(latest, withSegmentStatus(
                        segment,
                        TranslationSegmentStatus.RUNNING,
                        segment.retryCount(),
                        null,
                        segment.translatedParagraphs()
                ));

                TranslationSegment translated = translateWithRetry(provider, latest, segment);
                if (get(jobId).status() == TranslationJobStatus.CANCELLED) {
                    return;
                }
                latest = saveSegment(latest, translated);
                if (translated.status() == TranslationSegmentStatus.FAILED) {
                    throw new BusinessException(translated.errorMessage());
                }
                job = latest;
            }
            TranslationJob latest = get(jobId);
            if (latest.status() != TranslationJobStatus.CANCELLED) {
                repository.save(withStatus(latest, TranslationJobStatus.COMPLETED, null));
            }
        } catch (Exception error) {
            TranslationJob latest = get(jobId);
            if (latest.status() != TranslationJobStatus.CANCELLED) {
                repository.save(withStatus(latest, TranslationJobStatus.FAILED, error.getMessage()));
            }
        }
    }

    private TranslationSegment translateWithRetry(TranslationProvider provider, TranslationJob job, TranslationSegment segment) {
        int maxRetries = job.providerConfig().retryCount();
        Exception lastError = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                TranslationResult result = provider.translate(new TranslationRequest(
                        job.jobId(),
                        segment.segmentId(),
                        segment.orderIndex(),
                        segment.chapterTitle(),
                        segment.sourceParagraphs(),
                        job.providerConfig(),
                        job.options()
                ));
                return withSegmentStatus(
                        segment,
                        TranslationSegmentStatus.COMPLETED,
                        attempt,
                        null,
                        result.translatedParagraphs()
                );
            } catch (Exception error) {
                lastError = error;
            }
        }
        return withSegmentStatus(
                segment,
                TranslationSegmentStatus.FAILED,
                maxRetries + 1,
                lastError == null ? "Translation failed." : lastError.getMessage(),
                segment.translatedParagraphs()
        );
    }

    private TranslationJob saveSegment(TranslationJob job, TranslationSegment updatedSegment) {
        List<TranslationSegment> segments = job.segments().stream()
                .map(segment -> segment.segmentId().equals(updatedSegment.segmentId()) ? updatedSegment : segment)
                .toList();
        TranslationJob updated = new TranslationJob(
                job.jobId(),
                job.source(),
                job.title(),
                job.status(),
                progress(segments),
                job.providerConfig(),
                job.options(),
                job.errorMessage(),
                job.createdAt(),
                Instant.now(),
                segments
        );
        return repository.save(updated);
    }

    private static TranslationJob withStatus(TranslationJob job, TranslationJobStatus status, String errorMessage) {
        List<TranslationSegment> segments = job.segments();
        if (status == TranslationJobStatus.FAILED) {
            segments = segments.stream()
                    .map(segment -> segment.status() == TranslationSegmentStatus.RUNNING
                            ? withSegmentStatus(
                            segment,
                            TranslationSegmentStatus.FAILED,
                            segment.retryCount(),
                            errorMessage,
                            segment.translatedParagraphs()
                    )
                            : segment)
                    .toList();
        }
        return new TranslationJob(
                job.jobId(),
                job.source(),
                job.title(),
                status,
                status == TranslationJobStatus.COMPLETED ? 100 : progress(segments),
                job.providerConfig(),
                job.options(),
                errorMessage,
                job.createdAt(),
                Instant.now(),
                segments
        );
    }

    private static TranslationSegment withSegmentStatus(
            TranslationSegment segment,
            TranslationSegmentStatus status,
            int retryCount,
            String errorMessage,
            List<String> translatedParagraphs
    ) {
        return new TranslationSegment(
                segment.segmentId(),
                segment.orderIndex(),
                segment.chapterTitle(),
                segment.sourceParagraphs(),
                translatedParagraphs,
                status,
                retryCount,
                errorMessage
        );
    }

    private static int progress(List<TranslationSegment> segments) {
        if (segments.isEmpty()) {
            return 0;
        }
        long completed = segments.stream()
                .filter(segment -> segment.status() == TranslationSegmentStatus.COMPLETED)
                .count();
        return (int) ((completed * 100) / segments.size());
    }

    private static List<String> translatedParagraphs(TranslationJob job) {
        List<String> paragraphs = new ArrayList<>();
        for (TranslationSegment segment : job.segments().stream()
                .sorted(Comparator.comparingInt(TranslationSegment::orderIndex))
                .toList()) {
            for (int index = 0; index < segment.sourceParagraphs().size(); index++) {
                String source = segment.sourceParagraphs().get(index);
                String translated = index < segment.translatedParagraphs().size()
                        ? segment.translatedParagraphs().get(index)
                        : "";
                appendByMode(paragraphs, job.options().outputMode(), source, translated);
            }
        }
        return paragraphs;
    }

    private static void appendByMode(
            List<String> paragraphs,
            TranslationOutputMode outputMode,
            String source,
            String translated
    ) {
        switch (outputMode) {
            case CHINESE_ONLY -> paragraphs.add(translated);
            case BILINGUAL -> {
                paragraphs.add(translated);
                paragraphs.add(source);
            }
            case ANNOTATED_ORIGINAL -> {
                paragraphs.add(translated);
                paragraphs.add("Original: " + source);
            }
        }
    }

    private static String translatedFileName(String fileName) {
        String baseName = FilenameUtils.getBaseName(fileName);
        String extension = FilenameUtils.getExtension(fileName);
        if (extension == null || extension.isBlank()) {
            return baseName + "-zh.txt";
        }
        return baseName + "-zh." + extension;
    }
}
