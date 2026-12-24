package com.advocate.office.domain.document;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Safe extractor for plain text (UTF-8), DOCX (zip-bomb & XXE safe),
 * embedded-text PDFs (Apache PDFBox 3.0.8 with page/char limits and scanned-page detection),
 * and image OCR flags (REQ-04-008). Does NOT perform OCR.
 */
@Component
public class SafeDocumentExtractor implements DocumentExtractor {

    static final int MAX_EXTRACTED_CHARS = 500_000;
    static final int MAX_PDF_PAGES = 200;
    static final int MAX_ZIP_ENTRIES = 200;
    static final long MAX_ZIP_UNCOMPRESSED_BYTES = 5L * 1024 * 1024;
    static final int MAX_DOCX_XML_BYTES = 2 * 1024 * 1024;
    static final Pattern PARAGRAPH_SPLIT = Pattern.compile("\\R\\s*\\R+");

    @Override
    public ExtractionResult extract(String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return new ExtractionResult("FAILED", List.of(), "EMPTY_DOCUMENT", "Document contains no bytes");
        }
        if (contentType == null) {
            return new ExtractionResult("FAILED", List.of(), "UNSUPPORTED_TYPE", "Unknown document content type");
        }
        if (contentType.startsWith("image/")) {
            return new ExtractionResult("OCR_REQUIRED", List.of(), "OCR_REQUIRED",
                    "Image file requires OCR; OCR is flagged-only in this release");
        }
        return switch (contentType) {
            case "text/plain" -> extractPlainText(bytes);
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> extractDocx(bytes);
            case "application/pdf" -> detectPdf(bytes);
            default -> new ExtractionResult("FAILED", List.of(), "UNSUPPORTED_TYPE",
                    "Unsupported content type for extraction");
        };
    }

    private ExtractionResult extractPlainText(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.isBlank()) {
            return new ExtractionResult("FAILED", List.of(), "EMPTY_TEXT",
                    "No usable text content was found in this document");
        }
        if (text.length() > MAX_EXTRACTED_CHARS) {
            return new ExtractionResult("FAILED", List.of(), "CONTENT_TOO_LARGE",
                    "Extracted text exceeds the 500,000-character limit");
        }
        List<Segment> segments = new ArrayList<>();
        int idx = 1;
        for (String chunk : PARAGRAPH_SPLIT.split(text.trim())) {
            String p = chunk.trim();
            if (!p.isEmpty()) {
                segments.add(new Segment("PARAGRAPH", idx++, p));
            }
        }
        if (segments.isEmpty()) {
            return new ExtractionResult("FAILED", List.of(), "EMPTY_TEXT",
                    "No usable text content was found in this document");
        }
        return new ExtractionResult("EXTRACTED", segments, null, null);
    }

    private ExtractionResult extractDocx(byte[] bytes) {
        byte[] documentXml = null;
        long totalUncompressed = 0;
        int entries = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            byte[] buf = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                entries++;
                if (entries > MAX_ZIP_ENTRIES) {
                    return new ExtractionResult("FAILED", List.of(), "ZIP_BOMB_LIMIT",
                            "DOCX archive exceeded the maximum entry limit");
                }
                boolean isDocumentXml = "word/document.xml".equals(entry.getName());
                ByteArrayOutputStream xmlOut = isDocumentXml ? new ByteArrayOutputStream() : null;
                long entryBytes = 0;
                int read;
                while ((read = zip.read(buf)) != -1) {
                    totalUncompressed += read;
                    entryBytes += read;
                    if (totalUncompressed > MAX_ZIP_UNCOMPRESSED_BYTES) {
                        return new ExtractionResult("FAILED", List.of(), "ZIP_BOMB_LIMIT",
                                "DOCX archive exceeded the maximum uncompressed size limit");
                    }
                    if (isDocumentXml) {
                        if (entryBytes > MAX_DOCX_XML_BYTES) {
                            return new ExtractionResult("FAILED", List.of(), "ZIP_BOMB_LIMIT",
                                    "DOCX XML exceeded the maximum size limit");
                        }
                        xmlOut.write(buf, 0, read);
                    }
                }
                if (isDocumentXml) {
                    documentXml = xmlOut.toByteArray();
                }
                zip.closeEntry();
            }
        } catch (IOException ex) {
            return new ExtractionResult("FAILED", List.of(), "CORRUPTED_DOCX",
                    "DOCX archive could not be read");
        }
        if (documentXml == null || documentXml.length == 0) {
            return new ExtractionResult("FAILED", List.of(), "CORRUPTED_DOCX",
                    "DOCX archive is missing word/document.xml");
        }
        return parseDocxXml(documentXml);
    }

    private ExtractionResult parseDocxXml(byte[] xmlBytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

            Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xmlBytes));
            NodeList paragraphs = doc.getElementsByTagNameNS("*", "p");
            List<Segment> segments = new ArrayList<>();
            int totalChars = 0;
            int idx = 1;
            for (int i = 0; i < paragraphs.getLength(); i++) {
                String text = collectText(paragraphs.item(i)).trim();
                if (!text.isEmpty()) {
                    totalChars += text.length();
                    if (totalChars > MAX_EXTRACTED_CHARS) {
                        return new ExtractionResult("FAILED", List.of(), "CONTENT_TOO_LARGE",
                                "Extracted text exceeds the 500,000-character limit");
                    }
                    segments.add(new Segment("PARAGRAPH", idx++, text));
                }
            }
            if (segments.isEmpty()) {
                return new ExtractionResult("FAILED", List.of(), "EMPTY_TEXT",
                        "No usable text content was found in this DOCX document");
            }
            return new ExtractionResult("EXTRACTED", segments, null, null);
        } catch (ParserConfigurationException | SAXException | IOException ex) {
            return new ExtractionResult("FAILED", List.of(), "CORRUPTED_DOCX",
                    "DOCX document XML could not be parsed safely");
        }
    }

    private static String collectText(Node node) {
        StringBuilder sb = new StringBuilder();
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            String local = child.getLocalName();
            if (child.getNodeType() == Node.TEXT_NODE) {
                sb.append(child.getNodeValue());
            } else if ("tab".equals(local)) {
                sb.append('\t');
            } else if ("br".equals(local) || "cr".equals(local)) {
                sb.append('\n');
            } else {
                sb.append(collectText(child));
            }
        }
        return sb.toString();
    }

    private ExtractionResult detectPdf(byte[] bytes) {
        // Real embedded-text extraction via Apache PDFBox 3.0.8 (no embedded-file extraction utility used).
        try (PDDocument pdf = Loader.loadPDF(new RandomAccessReadBuffer(bytes))) {
            int pages = pdf.getNumberOfPages();
            if (pages == 0) {
                return new ExtractionResult("FAILED", List.of(), "EMPTY_PDF",
                        "PDF contains no pages");
            }
            if (pages > MAX_PDF_PAGES) {
                return new ExtractionResult("FAILED", List.of(), "PAGE_LIMIT_EXCEEDED",
                        "PDF exceeds the maximum supported limit of " + MAX_PDF_PAGES + " pages");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            List<Segment> segments = new ArrayList<>();
            int totalChars = 0;
            int emptyPages = 0;
            for (int page = 1; page <= pages; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = stripper.getText(pdf);
                String cleaned = text == null ? "" : text.trim();
                if (cleaned.isEmpty()) {
                    emptyPages++;
                    continue;
                }
                totalChars += cleaned.length();
                if (totalChars > MAX_EXTRACTED_CHARS) {
                    return new ExtractionResult("FAILED", List.of(), "CONTENT_TOO_LARGE",
                            "Extracted PDF text exceeds the 500,000-character limit");
                }
                segments.add(new Segment("PAGE", page, cleaned));
            }
            if (segments.isEmpty()) {
                return new ExtractionResult("OCR_REQUIRED", List.of(), "SCANNED_PDF_OCR_REQUIRED",
                        "PDF contains no embedded text (" + pages + " page(s)); OCR is required and not enabled");
            }
            if (emptyPages > 0) {
                return new ExtractionResult("EXTRACTED", segments, "PARTIAL_OCR_REQUIRED",
                        emptyPages + " of " + pages + " page(s) contained no embedded text and may require OCR");
            }
            return new ExtractionResult("EXTRACTED", segments, null, null);
        } catch (InvalidPasswordException ex) {
            return new ExtractionResult("FAILED", List.of(), "ENCRYPTED_PDF",
                    "Password-protected PDF cannot be extracted");
        } catch (IOException | RuntimeException ex) {
            return new ExtractionResult("FAILED", List.of(), "CORRUPTED_PDF",
                    "PDF document could not be parsed safely");
        }
    }
}
