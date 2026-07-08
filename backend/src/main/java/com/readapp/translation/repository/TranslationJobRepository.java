package com.readapp.translation.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.readapp.translation.model.TranslationJob;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
public class TranslationJobRepository {

    private final ObjectMapper objectMapper;
    private final Path storageDirectory;

    public TranslationJobRepository(
            ObjectMapper objectMapper,
            @Value("${readapp.translation.storage-dir:data/translations}") String storageDirectory
    ) {
        this.objectMapper = objectMapper;
        this.storageDirectory = Path.of(storageDirectory);
    }

    public synchronized TranslationJob save(TranslationJob job) {
        try {
            Files.createDirectories(storageDirectory);
            Path target = filePath(job.jobId());
            Path temp = storageDirectory.resolve(job.jobId() + ".tmp");
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), job);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return job;
        } catch (IOException error) {
            throw new IllegalStateException("Failed to save translation job: " + job.jobId(), error);
        }
    }

    public synchronized Optional<TranslationJob> findById(String jobId) {
        Path path = filePath(jobId);
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        return Optional.of(read(path));
    }

    public synchronized List<TranslationJob> findAll() {
        if (!Files.exists(storageDirectory)) {
            return List.of();
        }
        try (var stream = Files.list(storageDirectory)) {
            return stream
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(this::read)
                    .sorted(Comparator.comparing(TranslationJob::createdAt).reversed())
                    .toList();
        } catch (IOException error) {
            throw new IllegalStateException("Failed to list translation jobs.", error);
        }
    }

    private TranslationJob read(Path path) {
        try {
            return objectMapper.readValue(path.toFile(), TranslationJob.class);
        } catch (IOException error) {
            throw new IllegalStateException("Failed to read translation job: " + path, error);
        }
    }

    private Path filePath(String jobId) {
        if (jobId == null || !jobId.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("Invalid translation job id.");
        }
        return storageDirectory.resolve(jobId + ".json");
    }
}
