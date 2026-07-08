package com.readapp.translation.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.readapp.document.model.DocumentMetadata;
import com.readapp.translation.model.TranslationJob;
import com.readapp.translation.model.TranslationJobStatus;
import com.readapp.translation.model.TranslationOptions;
import com.readapp.translation.model.TranslationProviderConfig;
import com.readapp.translation.model.TranslationSegment;
import com.readapp.translation.model.TranslationSegmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TranslationJobRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void savesAndReadsJobJson() {
        TranslationJobRepository repository = new TranslationJobRepository(objectMapper(), tempDir.toString());
        TranslationJob job = new TranslationJob(
                "job-1",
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

        repository.save(job);

        assertThat(repository.findById("job-1")).hasValueSatisfying(saved -> {
            assertThat(saved.title()).isEqualTo("Book");
            assertThat(saved.segments()).hasSize(1);
        });
        assertThat(repository.findAll()).extracting(TranslationJob::jobId).containsExactly("job-1");
    }

    private static ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }
}
