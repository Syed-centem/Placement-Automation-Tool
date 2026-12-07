package com.recruitment.placement_system.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

@Service
public class PdfExtractionService {

    public String extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) return "";
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        try {
            byte[] bytes = file.getBytes();
            if (filename.endsWith(".pdf")) {
                return extractFromPdfBytes(bytes);
            }
            return new String(bytes, StandardCharsets.UTF_8).replaceAll("[^\\x20-\\x7E\\n\\r\\t]", " ").trim();
        } catch (Exception e) {
            return "";
        }
    }

    public String extractTextFromPath(Path path) {
        if (path == null || !Files.exists(path)) return "";
        try {
            byte[] bytes = Files.readAllBytes(path);
            if (path.toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
                return extractFromPdfBytes(bytes);
            }
            return new String(bytes, StandardCharsets.UTF_8).replaceAll("[^\\x20-\\x7E\\n\\r\\t]", " ").trim();
        } catch (Exception e) {
            return "";
        }
    }

    private String extractFromPdfBytes(byte[] bytes) {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(doc);
            return text != null ? text.replaceAll("\\r\\n", "\n").trim() : "";
        } catch (Exception e) {
            return "";
        }
    }
}
