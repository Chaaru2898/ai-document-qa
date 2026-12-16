package com.chaaru.docqa.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Extracts plain text from uploaded PDF, .txt, and .md files. */
@Service
public class TextExtractor {

    public String extract(String filename, byte[] bytes) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        try {
            if (lower.endsWith(".pdf")) {
                try (PDDocument doc = Loader.loadPDF(bytes)) {
                    return new PDFTextStripper().getText(doc);
                }
            }
            if (lower.endsWith(".txt") || lower.endsWith(".md")) {
                return new String(bytes, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read text from '" + filename + "': " + e.getMessage());
        }
        throw new IllegalArgumentException(
                "Unsupported file type for '" + filename + "'. Please upload a .pdf, .txt, or .md file.");
    }
}
