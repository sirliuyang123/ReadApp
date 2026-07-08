package com.readapp.document.parser;

import com.readapp.document.model.DocumentMetadata;
import com.readapp.document.model.DocumentPage;
import com.readapp.document.model.ParsedDocument;
import com.readapp.document.model.SupportedFormat;
import com.readapp.document.ocr.PdfOcrService;
import com.readapp.document.service.DocumentNormalizeService;
import com.readapp.document.service.DocumentNormalizeService.NormalizedDocument;
import com.readapp.document.service.DocumentNormalizeService.PageText;
import org.apache.commons.io.FilenameUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class PdfDocumentParser implements DocumentParser {

    private static final Logger log = LogManager.getLogger(PdfDocumentParser.class);

    private final DocumentNormalizeService normalizeService;
    private final ObjectProvider<PdfOcrService> ocrServices;

    public PdfDocumentParser(DocumentNormalizeService normalizeService, ObjectProvider<PdfOcrService> ocrServices) {
        this.normalizeService = normalizeService;
        this.ocrServices = ocrServices;
    }

    @Override
    public Set<SupportedFormat> supportedFormats() {
        return Set.of(new SupportedFormat("pdf", "PDF", "pdf"));
    }

    @Override
    public ParsedDocument parse(MultipartFile file) throws IOException {
        byte[] content = file.getBytes();
        try (PDDocument pdf = Loader.loadPDF(content)) {
            log.info("PDF loaded: fileName={}, pages={}, encrypted={}", file.getOriginalFilename(), pdf.getNumberOfPages(), pdf.isEncrypted());
            List<PageText> pages = extractSelectableText(pdf);
            int rawCharacters = pages.stream().mapToInt(page -> page.text() == null ? 0 : page.text().length()).sum();
            log.info("PDF selectable text extracted: fileName={}, pages={}, rawCharacters={}", file.getOriginalFilename(), pages.size(), rawCharacters);
            if (isBlankDocument(pages)) {
                log.warn("PDF contains no selectable text, trying OCR extension point: fileName={}", file.getOriginalFilename());
                pages = extractWithOcr(file);
            }
            if (isBlankDocument(pages)) {
                throw new IOException("PDF does not contain selectable text. OCR support is reserved but not configured yet.");
            }

            String fallbackTitle = fallbackTitle(file, pdf.getDocumentInformation());
            NormalizedDocument normalized = normalizeService.normalizePdfPages(pages, fallbackTitle);
            List<String> toc = mergeOutlines(readOutlineTitles(pdf), normalized.tableOfContents());
            log.info(
                    "PDF normalized: fileName={}, title={}, paragraphs={}, pageParagraphSets={}, tocEntries={}",
                    file.getOriginalFilename(),
                    normalized.title(),
                    normalized.paragraphs().size(),
                    normalized.pageParagraphs().size(),
                    toc.size()
            );
            return new ParsedDocument(
                    metadata(file, pdf, normalized.paragraphs()),
                    normalized.title(),
                    normalized.paragraphs(),
                    toDocumentPages(normalized.pageParagraphs(), pages),
                    toc
            );
        }
    }

    private static List<PageText> extractSelectableText(PDDocument pdf) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setSortByPosition(true);
        List<PageText> pages = new ArrayList<>();
        int pageCount = pdf.getNumberOfPages();
        for (int page = 1; page <= pageCount; page++) {
            stripper.setStartPage(page);
            stripper.setEndPage(page);
            pages.add(new PageText(page, stripper.getText(pdf)));
        }
        return pages;
    }

    private List<PageText> extractWithOcr(MultipartFile file) throws IOException {
        for (PdfOcrService ocrService : ocrServices) {
            var pages = ocrService.extractText(file);
            if (pages.isPresent() && !isBlankDocument(pages.get())) {
                return pages.get();
            }
        }
        return List.of();
    }

    private static DocumentMetadata metadata(MultipartFile file, PDDocument pdf, List<String> paragraphs) {
        int characters = paragraphs.stream().mapToInt(String::length).sum();
        Map<String, String> properties = new LinkedHashMap<>();
        PDDocumentInformation information = pdf.getDocumentInformation();
        putIfPresent(properties, "title", information.getTitle());
        putIfPresent(properties, "author", information.getAuthor());
        putIfPresent(properties, "subject", information.getSubject());
        putIfPresent(properties, "keywords", information.getKeywords());
        putIfPresent(properties, "creator", information.getCreator());
        putIfPresent(properties, "producer", information.getProducer());

        return new DocumentMetadata(
                file.getOriginalFilename(),
                FilenameUtils.getExtension(file.getOriginalFilename()),
                file.getSize(),
                paragraphs.size(),
                characters,
                pdf.getNumberOfPages(),
                properties
        );
    }

    private static void putIfPresent(Map<String, String> properties, String key, String value) {
        if (value != null && !value.isBlank()) {
            properties.put(key, value.trim());
        }
    }

    private static List<DocumentPage> toDocumentPages(List<List<String>> pageParagraphs, List<PageText> sourcePages) {
        List<DocumentPage> pages = new ArrayList<>();
        for (int index = 0; index < pageParagraphs.size(); index++) {
            int pageNumber = index < sourcePages.size() ? sourcePages.get(index).pageNumber() : index + 1;
            List<String> paragraphs = pageParagraphs.get(index);
            String title = paragraphs.stream().filter(PdfDocumentParser::looksLikePageTitle).findFirst().orElse("Page " + pageNumber);
            pages.add(new DocumentPage(pageNumber, title, paragraphs));
        }
        return pages;
    }

    private static boolean looksLikePageTitle(String paragraph) {
        return paragraph.length() <= 80;
    }

    private static String fallbackTitle(MultipartFile file, PDDocumentInformation information) {
        if (information != null && information.getTitle() != null && !information.getTitle().isBlank()) {
            return information.getTitle().trim();
        }
        return FilenameUtils.getBaseName(file.getOriginalFilename());
    }

    private static List<String> readOutlineTitles(PDDocument pdf) {
        PDDocumentOutline outline = pdf.getDocumentCatalog().getDocumentOutline();
        if (outline == null) {
            return List.of();
        }
        List<String> titles = new ArrayList<>();
        appendOutlineTitles(outline.getFirstChild(), titles);
        return titles;
    }

    private static void appendOutlineTitles(PDOutlineItem item, List<String> titles) {
        PDOutlineItem current = item;
        while (current != null) {
            if (current.getTitle() != null && !current.getTitle().isBlank()) {
                titles.add(current.getTitle().trim());
            }
            appendOutlineTitles(current.getFirstChild(), titles);
            current = current.getNextSibling();
        }
    }

    private static List<String> mergeOutlines(List<String> outlines, List<String> detectedTitles) {
        if (!outlines.isEmpty()) {
            return outlines;
        }
        return detectedTitles;
    }

    private static boolean isBlankDocument(List<PageText> pages) {
        return pages == null || pages.stream().allMatch(page -> page.text() == null || page.text().isBlank());
    }
}
