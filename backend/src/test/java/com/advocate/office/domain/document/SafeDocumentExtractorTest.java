package com.advocate.office.domain.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

class SafeDocumentExtractorTest {

    private final SafeDocumentExtractor extractor = new SafeDocumentExtractor();

    @Test
    void extractsMultilingualPlainTextWithParagraphLocations() {
        String text = "Paragraph one with INR 12,450.\n\nతెలుగు వాక్యం రెండవది.\n\nहिंदी तीसरा पैराग्राफ.";
        var result = extractor.extract("text/plain", text.getBytes(StandardCharsets.UTF_8));
        assertThat(result.status()).isEqualTo("EXTRACTED");
        assertThat(result.segments()).hasSize(3);
        assertThat(result.segments().get(0).locationType()).isEqualTo("PARAGRAPH");
        assertThat(result.segments().get(0).locationIndex()).isEqualTo(1);
        assertThat(result.segments().get(1).text()).isEqualTo("తెలుగు వాక్యం రెండవది.");
        assertThat(result.segments().get(2).text()).isEqualTo("हिंदी तीसरा पैराग्राफ.");
    }

    @Test
    void rejectsWhitespaceOnlyText() {
        var result = extractor.extract("text/plain", "   \n\n\t ".getBytes(StandardCharsets.UTF_8));
        assertThat(result.status()).isEqualTo("FAILED");
        assertThat(result.warningCode()).isEqualTo("EMPTY_TEXT");
    }

    @Test
    void extractsDocxParagraphsAndBlocksXxeAndCorruption() throws Exception {
        byte[] valid = buildDocx("""
                <?xml version="1.0" encoding="UTF-8"?>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body>
                    <w:p><w:r><w:t>Affidavit draft header</w:t></w:r></w:p>
                    <w:p><w:r><w:t>दिनांक 4 मार्च 2025</w:t></w:r></w:p>
                  </w:body>
                </w:document>
                """);
        var ok = extractor.extract(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", valid);
        assertThat(ok.status()).isEqualTo("EXTRACTED");
        assertThat(ok.segments()).hasSize(2);
        assertThat(ok.segments().get(0).text()).isEqualTo("Affidavit draft header");
        assertThat(ok.segments().get(1).text()).isEqualTo("दिनांक 4 मार्च 2025");

        byte[] xxe = buildDocx("""
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body><w:p><w:r><w:t>&xxe;</w:t></w:r></w:p></w:body>
                </w:document>
                """);
        var blocked = extractor.extract(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", xxe);
        assertThat(blocked.status()).isEqualTo("FAILED");
        assertThat(blocked.warningCode()).isEqualTo("CORRUPTED_DOCX");

        var corrupt = extractor.extract(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                new byte[]{'P', 'K', 0x03, 0x04, 0x00, 0x01});
        assertThat(corrupt.status()).isEqualTo("FAILED");
        assertThat(corrupt.warningCode()).isEqualTo("CORRUPTED_DOCX");
    }

    @Test
    void extractsPdfTextDetectsEncryptedScannedMixedCorruptEmptyAndOverLimit() throws Exception {
        // Image still flagged OCR_REQUIRED.
        var img = extractor.extract("image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        assertThat(img.status()).isEqualTo("OCR_REQUIRED");

        // Multi-page PDF with known embedded text -> exact page numbers & content.
        byte[] multiPage = buildPdf(new String[]{
                "Case OS 42/2026 - Claim amount Rs. 500000.",
                "Hearing adjourned to 2026-08-15 for counter."
        }, false);
        var ok = extractor.extract("application/pdf", multiPage);
        assertThat(ok.status()).isEqualTo("EXTRACTED");
        assertThat(ok.warningCode()).isNull();
        assertThat(ok.segments()).hasSize(2);
        assertThat(ok.segments().get(0).locationType()).isEqualTo("PAGE");
        assertThat(ok.segments().get(0).locationIndex()).isEqualTo(1);
        assertThat(ok.segments().get(0).text()).contains("OS 42/2026").contains("500000");
        assertThat(ok.segments().get(1).locationIndex()).isEqualTo(2);
        assertThat(ok.segments().get(1).text()).contains("2026-08-15");

        // Mixed scanned + text PDF -> EXTRACTED with PARTIAL_OCR_REQUIRED warning.
        byte[] mixed = buildPdf(new String[]{"Page one text only", ""}, false);
        var partial = extractor.extract("application/pdf", mixed);
        assertThat(partial.status()).isEqualTo("EXTRACTED");
        assertThat(partial.warningCode()).isEqualTo("PARTIAL_OCR_REQUIRED");
        assertThat(partial.segments()).hasSize(1);
        assertThat(partial.warningMessage()).contains("1 of 2");

        // Blank/scanned PDF -> OCR_REQUIRED.
        byte[] scanned = buildPdf(new String[]{"", ""}, false);
        var ocr = extractor.extract("application/pdf", scanned);
        assertThat(ocr.status()).isEqualTo("OCR_REQUIRED");
        assertThat(ocr.warningCode()).isEqualTo("SCANNED_PDF_OCR_REQUIRED");

        // Password-protected PDF -> ENCRYPTED_PDF.
        byte[] encrypted = buildPdf(new String[]{"Secret text"}, true);
        var enc = extractor.extract("application/pdf", encrypted);
        assertThat(enc.status()).isEqualTo("FAILED");
        assertThat(enc.warningCode()).isEqualTo("ENCRYPTED_PDF");

        // Empty (0-page) PDF -> EMPTY_PDF.
        byte[] zeroPage = buildPdf(new String[]{}, false);
        var empty = extractor.extract("application/pdf", zeroPage);
        assertThat(empty.status()).isEqualTo("FAILED");
        assertThat(empty.warningCode()).isEqualTo("EMPTY_PDF");

        // Over page limit (> 200 pages) -> PAGE_LIMIT_EXCEEDED.
        byte[] tooMany = buildPdf(new String[SafeDocumentExtractor.MAX_PDF_PAGES + 1], false);
        var limit = extractor.extract("application/pdf", tooMany);
        assertThat(limit.status()).isEqualTo("FAILED");
        assertThat(limit.warningCode()).isEqualTo("PAGE_LIMIT_EXCEEDED");

        // Corrupted PDF -> CORRUPTED_PDF.
        var corrupt = extractor.extract("application/pdf",
                "%PDF-1.4\nnot-a-valid-xref".getBytes(StandardCharsets.ISO_8859_1));
        assertThat(corrupt.status()).isEqualTo("FAILED");
        assertThat(corrupt.warningCode()).isEqualTo("CORRUPTED_PDF");
    }

    private static byte[] buildPdf(String[] pageTexts, boolean encrypt) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                doc.addPage(page);
                if (text != null && !text.isEmpty()) {
                    try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                        cs.beginText();
                        cs.setFont(font, 12);
                        cs.newLineAtOffset(50, 700);
                        cs.showText(text);
                        cs.endText();
                    }
                }
            }
            if (encrypt) {
                StandardProtectionPolicy policy = new StandardProtectionPolicy(
                        "owner-pass", "user-pass", new AccessPermission());
                policy.setEncryptionKeyLength(128);
                doc.protect(policy);
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private static byte[] buildDocx(String xml) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(xml.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }
}
