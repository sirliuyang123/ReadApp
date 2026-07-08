package com.readapp.document.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class DocumentNormalizeService {

    private static final Pattern PAGE_NUMBER = Pattern.compile(
            "^(?:page\\s*)?\\d+(?:\\s*/\\s*\\d+)?$|^\\d+\\s+of\\s+\\d+$|^-\\s*\\d+\\s*-$|^第\\s*\\d+\\s*页$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern FOOTER_LINE = Pattern.compile(".*(?:https?://|www\\.|\\.gov/|\\.com/|uscis\\.gov).*", Pattern.CASE_INSENSITIVE);
    private static final Pattern CHAPTER_TITLE = Pattern.compile(
            "^(chapter\\s+\\d+|part\\s+\\d+|第[一二三四五六七八九十百千万0-9]+[章节部篇卷回]|[0-9]+(?:\\.[0-9]+)*\\s+\\S+).{0,80}$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern TERMINAL_PUNCTUATION = Pattern.compile(".*[。！？；.!?;:：]$");
    private static final Pattern UNORDERED_ITEM = Pattern.compile("^(?:[-+*]|•)\\s*\\S+.*$");
    private static final Pattern ORDERED_ITEM = Pattern.compile("^\\d{1,4}[.)]\\s+\\S+.*$");
    private static final Pattern MARKDOWN_HEADING = Pattern.compile("^#{1,6}\\s+\\S+.*$");
    private static final Pattern MARKDOWN_BOUNDARY = Pattern.compile("^(?:```|~~~|>|-{3,}|_{3,}|\\*{3,}).*$");

    public NormalizedDocument normalizePdfPages(List<PageText> pages, String fallbackTitle) {
        Set<String> repeatedMargins = repeatedMarginLines(pages);
        List<List<String>> pageParagraphs = new ArrayList<>();
        List<String> allParagraphs = new ArrayList<>();
        LinkedHashSet<String> toc = new LinkedHashSet<>();

        for (PageText page : pages) {
            List<String> normalized = normalizeLines(page.text(), repeatedMargins);
            List<String> paragraphs = mergeLinesIntoParagraphs(normalized);
            pageParagraphs.add(paragraphs);
            allParagraphs.addAll(paragraphs);
            paragraphs.stream()
                    .filter(DocumentNormalizeService::looksLikeChapterTitle)
                    .forEach(toc::add);
        }

        String title = guessTitle(fallbackTitle, allParagraphs, toc);
        return new NormalizedDocument(title, allParagraphs, pageParagraphs, List.copyOf(toc));
    }

    private static Set<String> repeatedMarginLines(List<PageText> pages) {
        Map<String, Integer> counts = new HashMap<>();
        for (PageText page : pages) {
            List<String> lines = rawLines(page.text());
            if (lines.isEmpty()) {
                continue;
            }
            int topLimit = Math.min(2, lines.size());
            for (int index = 0; index < topLimit; index++) {
                countMarginLine(counts, lines.get(index));
            }
            int bottomStart = Math.max(topLimit, lines.size() - 3);
            for (int index = bottomStart; index < lines.size(); index++) {
                countMarginLine(counts, lines.get(index));
            }
        }

        int threshold = pages.size() < 3 ? pages.size() : Math.max(3, (pages.size() + 1) / 2);
        Set<String> repeated = new LinkedHashSet<>();
        counts.forEach((line, count) -> {
            if (count >= threshold && !PAGE_NUMBER.matcher(line).matches()) {
                repeated.add(line);
            }
        });
        return repeated;
    }

    private static void countMarginLine(Map<String, Integer> counts, String line) {
        String normalized = canonicalMarginLine(line);
        if (!normalized.isBlank()) {
            counts.merge(normalized, 1, Integer::sum);
        }
    }

    private static List<String> normalizeLines(String text, Set<String> repeatedMargins) {
        return rawLines(text).stream()
                .map(DocumentNormalizeService::normalizeSpace)
                .filter(line -> !line.isBlank())
                .filter(line -> !PAGE_NUMBER.matcher(line).matches())
                .filter(line -> !FOOTER_LINE.matcher(line).matches())
                .filter(line -> !repeatedMargins.contains(canonicalMarginLine(line)))
                .toList();
    }

    private static List<String> rawLines(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return text.lines().toList();
    }

    private static List<String> mergeLinesIntoParagraphs(List<String> lines) {
        List<String> paragraphs = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String line : lines) {
            if (current.isEmpty()) {
                current.append(line);
                continue;
            }

            String previous = current.toString();
            if (isMarkdownBoundary(previous)
                    || isMarkdownBoundary(line)
                    || isListOrNumberedItem(previous)
                    || isListOrNumberedItem(line)
                    || looksLikeChapterTitle(previous)
                    || looksLikeChapterTitle(line)
                    || shouldStartNewParagraph(previous, line)) {
                paragraphs.add(previous);
                current.setLength(0);
                current.append(line);
            } else if (previous.endsWith("-") && startsWithLowercaseAscii(line)) {
                current.setLength(current.length() - 1);
                current.append(line);
            } else if (needsSpace(previous, line)) {
                current.append(' ').append(line);
            } else {
                current.append(line);
            }
        }

        if (!current.isEmpty()) {
            paragraphs.add(current.toString());
        }
        return paragraphs.stream()
                .map(DocumentNormalizeService::normalizeSpace)
                .filter(paragraph -> !paragraph.isBlank())
                .toList();
    }

    private static boolean shouldStartNewParagraph(String previous, String line) {
        return TERMINAL_PUNCTUATION.matcher(previous).matches()
                && (startsWithIndentSignal(line) || startsWithUppercaseAscii(line) || line.length() < 60);
    }

    private static boolean isListOrNumberedItem(String value) {
        String normalized = normalizeSpace(value);
        return UNORDERED_ITEM.matcher(normalized).matches()
                || ORDERED_ITEM.matcher(normalized).matches()
                || MARKDOWN_HEADING.matcher(normalized).matches();
    }

    private static boolean isMarkdownBoundary(String value) {
        return MARKDOWN_BOUNDARY.matcher(normalizeSpace(value)).matches();
    }

    private static boolean startsWithIndentSignal(String line) {
        return line.startsWith("　") || line.startsWith("    ");
    }

    private static boolean needsSpace(String previous, String line) {
        return endsWithAsciiLetterOrDigit(previous) && startsWithAsciiLetterOrDigit(line);
    }

    private static boolean endsWithAsciiLetterOrDigit(String value) {
        if (value.isEmpty()) {
            return false;
        }
        char last = value.charAt(value.length() - 1);
        return last < 128 && Character.isLetterOrDigit(last);
    }

    private static boolean startsWithAsciiLetterOrDigit(String value) {
        if (value.isEmpty()) {
            return false;
        }
        char first = value.charAt(0);
        return first < 128 && Character.isLetterOrDigit(first);
    }

    private static boolean startsWithLowercaseAscii(String value) {
        return !value.isEmpty() && value.charAt(0) >= 'a' && value.charAt(0) <= 'z';
    }

    private static boolean startsWithUppercaseAscii(String value) {
        return !value.isEmpty() && value.charAt(0) >= 'A' && value.charAt(0) <= 'Z';
    }

    private static boolean looksLikeChapterTitle(String paragraph) {
        String value = normalizeSpace(paragraph);
        if (value.length() > 90) {
            return false;
        }
        if (CHAPTER_TITLE.matcher(value).matches()) {
            return true;
        }
        long letters = value.codePoints().filter(Character::isLetter).count();
        return value.length() >= 2
                && value.length() <= 36
                && letters >= 2
                && value.equals(value.toUpperCase(Locale.ROOT))
                && value.matches(".*[A-Z].*");
    }

    private static String guessTitle(String fallbackTitle, List<String> paragraphs, Set<String> toc) {
        if (!toc.isEmpty()) {
            return toc.iterator().next();
        }
        return paragraphs.stream()
                .filter(paragraph -> paragraph.length() <= 80)
                .findFirst()
                .orElse(fallbackTitle);
    }

    private static String normalizeSpace(String value) {
        return value == null ? "" : value.replace('\u00A0', ' ').trim().replaceAll("[ \\t]+", " ");
    }

    private static String canonicalMarginLine(String value) {
        return normalizeSpace(value).replaceAll("\\d+", "#");
    }

    public record PageText(int pageNumber, String text) {
    }

    public record NormalizedDocument(
            String title,
            List<String> paragraphs,
            List<List<String>> pageParagraphs,
            List<String> tableOfContents
    ) {
    }
}
