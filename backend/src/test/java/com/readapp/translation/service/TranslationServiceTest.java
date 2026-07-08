package com.readapp.translation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.readapp.conversion.model.ConversionResult;
import com.readapp.conversion.writer.EpubDocumentWriter;
import com.readapp.document.model.DocumentMetadata;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.service.DocumentService;
import com.readapp.translation.model.TranslationJob;
import com.readapp.translation.model.TranslationJobCreateRequest;
import com.readapp.translation.model.TranslationJobStatus;
import com.readapp.translation.model.TranslationOptions;
import com.readapp.translation.model.TranslationOutputMode;
import com.readapp.translation.model.TranslationProviderConfig;
import com.readapp.translation.model.TranslationSegment;
import com.readapp.translation.model.TranslationSegmentStatus;
import com.readapp.translation.model.TranslationStyle;
import com.readapp.translation.provider.MockTranslationProvider;
import com.readapp.translation.provider.TranslationProviderRegistry;
import com.readapp.translation.repository.TranslationJobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TranslationServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void createsCompletesAndExportsBilingualEpub() {
        DocumentService documentService = mock(DocumentService.class);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "book.txt",
                "text/plain",
                "Hello\nWorld".getBytes(StandardCharsets.UTF_8)
        );
        when(documentService.parse(file)).thenReturn(new ParsedDocument(
                new DocumentMetadata("book.txt", "txt", 11, 2, 10),
                "Book",
                List.of("Hello", "World")
        ));
        TranslationService service = service(documentService);
        TranslationJobCreateRequest request = new TranslationJobCreateRequest(
                TranslationProviderConfig.defaults(),
                new TranslationOptions(
                        TranslationOutputMode.BILINGUAL,
                        TranslationStyle.PLAIN,
                        true,
                        List.of(),
                        List.of(),
                        Map.of()
                )
        );

        TranslationJob job = service.create(file, request);

        TranslationJob completed = service.get(job.jobId());
        assertThat(completed.status()).isEqualTo(TranslationJobStatus.COMPLETED);
        assertThat(completed.progress()).isEqualTo(100);
        assertThat(service.segments(job.jobId()).get(0).translatedParagraphs())
                .containsExactly("[MOCK-ZH] Hello", "[MOCK-ZH] World");

        ConversionResult result = service.exportEpub(job.jobId());

        assertThat(result.outputFileName()).isEqualTo("book-zh.epub");
        assertThat(result.contentEncoding()).isEqualTo("base64");
        assertThat(unzip(result).get("OEBPS/chapter-1.xhtml"))
                .contains("[MOCK-ZH] Hello", "Hello", "[MOCK-ZH] World", "World");
    }

    @Test
    void marksInterruptedPendingJobsAsFailed() {
        DocumentService documentService = mock(DocumentService.class);
        TranslationService service = service(documentService);
        TranslationJob interrupted = new TranslationJob(
                "job-pending",
                new DocumentMetadata("book.txt", "txt", 10, 1, 5),
                "Book",
                TranslationJobStatus.PENDING,
                0,
                TranslationProviderConfig.defaults(),
                TranslationOptions.defaults(),
                null,
                Instant.now(),
                Instant.now(),
                List.of(new TranslationSegment(
                        "seg-00001",
                        0,
                        "Book",
                        List.of("Hello"),
                        List.of(),
                        TranslationSegmentStatus.PENDING,
                        0,
                        null
                ))
        );
        repository().save(interrupted);

        service.markInterruptedJobs();

        assertThat(service.get("job-pending").status()).isEqualTo(TranslationJobStatus.FAILED);
    }

    private TranslationService service(DocumentService documentService) {
        return new TranslationService(
                documentService,
                new TranslationSegmenter(8),
                repository(),
                new TranslationProviderRegistry(List.of(new MockTranslationProvider())),
                Runnable::run,
                new EpubDocumentWriter()
        );
    }

    private TranslationJobRepository repository() {
        return new TranslationJobRepository(new ObjectMapper().findAndRegisterModules(), tempDir.toString());
    }

    private static Map<String, String> unzip(ConversionResult result) {
        Map<String, String> entries = new HashMap<>();
        byte[] epub = Base64.getDecoder().decode(result.content());
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(epub), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
            return entries;
        } catch (Exception error) {
            throw new AssertionError("Failed to read generated EPUB.", error);
        }
    }
}
