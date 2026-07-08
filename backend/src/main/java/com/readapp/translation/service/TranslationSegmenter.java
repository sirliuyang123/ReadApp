package com.readapp.translation.service;

import com.readapp.document.model.ParsedDocument;
import com.readapp.translation.model.TranslationSegment;
import com.readapp.translation.model.TranslationSegmentStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TranslationSegmenter {

    private final int maxParagraphsPerSegment;

    public TranslationSegmenter(@Value("${readapp.translation.segment-size:8}") int maxParagraphsPerSegment) {
        this.maxParagraphsPerSegment = Math.max(1, maxParagraphsPerSegment);
    }

    public List<TranslationSegment> segment(ParsedDocument document) {
        List<String> paragraphs = document.paragraphs().stream()
                .map(String::trim)
                .filter(paragraph -> !paragraph.isBlank())
                .toList();
        if (paragraphs.isEmpty()) {
            return List.of();
        }

        Set<String> tocTitles = new HashSet<>(document.tableOfContents());
        List<TranslationSegment> segments = new ArrayList<>();
        List<String> currentParagraphs = new ArrayList<>();
        String currentChapter = document.title() == null || document.title().isBlank()
                ? "Chapter 1"
                : document.title();

        for (String paragraph : paragraphs) {
            boolean chapterBoundary = isChapterTitle(paragraph, tocTitles);
            if (chapterBoundary && !currentParagraphs.isEmpty()) {
                flush(segments, currentChapter, currentParagraphs);
                currentParagraphs.clear();
                currentChapter = paragraph;
            } else if (chapterBoundary) {
                currentChapter = paragraph;
            }

            currentParagraphs.add(paragraph);
            if (currentParagraphs.size() >= maxParagraphsPerSegment) {
                flush(segments, currentChapter, currentParagraphs);
                currentParagraphs.clear();
            }
        }

        if (!currentParagraphs.isEmpty()) {
            flush(segments, currentChapter, currentParagraphs);
        }
        return segments;
    }

    private static void flush(List<TranslationSegment> segments, String chapterTitle, List<String> paragraphs) {
        int orderIndex = segments.size();
        segments.add(new TranslationSegment(
                "seg-" + String.format("%05d", orderIndex + 1),
                orderIndex,
                chapterTitle,
                List.copyOf(paragraphs),
                List.of(),
                TranslationSegmentStatus.PENDING,
                0,
                null
        ));
    }

    private static boolean isChapterTitle(String paragraph, Set<String> tocTitles) {
        String value = paragraph == null ? "" : paragraph.trim();
        if (value.isBlank() || value.length() > 100) {
            return false;
        }
        if (tocTitles.contains(value)) {
            return true;
        }
        return value.matches("(?i)^(chapter|part|book)\\s+\\d+.*")
                || value.matches("^[0-9]+(?:\\.[0-9]+)*\\s+\\S.{0,80}$")
                || value.matches("^[A-Z][A-Z0-9 :'\\-]{2,80}$");
    }
}
