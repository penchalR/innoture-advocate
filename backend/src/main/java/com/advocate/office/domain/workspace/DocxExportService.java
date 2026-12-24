package com.advocate.office.domain.workspace;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Service;

/**
 * Phase 6 (DEF-020): Pure-Java OOXML (.docx) exporter with zero extra dependencies.
 * Features: A4 geometry (11906x16838 twips), 1-inch margins, configurable letterhead,
 * running header & footer with OOXML PAGE/NUMPAGES fields, metadata table, draft watermark
 * banner, numbered/structured sections, source references table, signature block, and full
 * UTF-8 Unicode preservation for English, Telugu, Hindi, Tamil, Kannada, and Malayalam.
 * Complex-script shaping is performed natively by Microsoft Word, LibreOffice, or Google Docs on open.
 */
@Service
public class DocxExportService {

    public record ExportSection(String heading, String content) {}
    public record ExportRef(String documentId, String location, String verification,
                            String availability, String excerpt) {}

    public record ExportPayload(
            String letterhead,
            String title,
            String docKind,
            String subType,
            String language,
            String status,
            int version,
            String caseRef,
            OffsetDateTime approvedAt,
            List<ExportSection> sections,
            List<String> notesOrWarnings,
            String notesHeading,
            List<ExportRef> sourceRefs) {}

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public byte[] render(ExportPayload p) {
        boolean approved = "APPROVED".equalsIgnoreCase(p.status());
        String statusBanner = approved
                ? "APPROVED — VERSION " + p.version()
                : "UNAPPROVED DRAFT (v" + p.version() + ") — ADVOCATE REVIEW REQUIRED";

        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            writeEntry(zip, "[Content_Types].xml", contentTypesXml());
            writeEntry(zip, "_rels/.rels", rootRelsXml());
            writeEntry(zip, "word/_rels/document.xml.rels", documentRelsXml());
            writeEntry(zip, "word/styles.xml", stylesXml());
            writeEntry(zip, "word/header1.xml", headerXml(p.letterhead(), p.title(), statusBanner, approved));
            writeEntry(zip, "word/footer1.xml", footerXml(approved));
            writeEntry(zip, "word/document.xml", documentXml(p, statusBanner, approved));
            zip.finish();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to build DOCX export", ex);
        }
    }

    private String documentXml(ExportPayload p, String statusBanner, boolean approved) {
        StringBuilder b = new StringBuilder(8192);
        b.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        b.append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"")
         .append(" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">");
        b.append("<w:body>");

        // Status banner box
        String bannerFill = approved ? "E6F4EA" : "FEF3C7";
        String bannerColor = approved ? "166534" : "92400E";
        b.append(shadedParagraph(statusBanner, bannerFill, bannerColor, true, 20));

        // Document title
        b.append(paragraph(p.title(), "Heading1", true, "1B2A4A", 32, 160, 80));

        // Metadata table
        String generated = OffsetDateTime.now().format(TS);
        String approvedText = approved && p.approvedAt() != null ? p.approvedAt().format(TS) : "Pending review";
        b.append(metadataTable(List.of(
                Map.entry("Document Kind", safe(p.docKind()) + " (" + safe(p.subType()) + ")"),
                Map.entry("Case Reference", safe(p.caseRef())),
                Map.entry("Language", safe(p.language()).toUpperCase()),
                Map.entry("Version / Status", "v" + p.version() + " — " + safe(p.status())),
                Map.entry("Approved At", approvedText),
                Map.entry("Exported At", generated)
        )));
        b.append(emptyParagraph());

        // Body sections
        int idx = 1;
        for (ExportSection s : p.sections()) {
            b.append(paragraph(idx + ". " + safe(s.heading()), "Heading2", true, "1B2A4A", 24, 160, 60));
            String content = safe(s.content());
            if (content.isEmpty()) {
                b.append(paragraph("—", "Normal", false, "6B7280", 21, 0, 80));
            } else {
                for (String line : content.split("\\r?\\n")) {
                    b.append(paragraph(line, "Normal", false, "111827", 21, 0, 80));
                }
            }
            idx++;
        }

        // Missing info / warnings
        if (p.notesOrWarnings() != null && !p.notesOrWarnings().isEmpty()) {
            b.append(paragraph(safe(p.notesHeading()), "Heading2", true, "92400E", 23, 180, 60));
            for (String item : p.notesOrWarnings()) {
                b.append(paragraph("• " + safe(item), "Normal", false, "374151", 20, 0, 50));
            }
        }

        // Evidence / source references table
        if (p.sourceRefs() != null && !p.sourceRefs().isEmpty()) {
            b.append(paragraph("Evidence & Source References", "Heading2", true, "1B2A4A", 23, 180, 60));
            b.append(sourceRefsTable(p.sourceRefs()));
        }

        // Advocate review / signature block
        b.append(emptyParagraph());
        b.append(paragraph("Advocate Review & Verification", "Heading2", true, "1B2A4A", 22, 200, 60));
        b.append(paragraph(
                approved
                        ? "This version was explicitly approved in VakeelDesk. Verify court-specific formatting and statutory citations before filing."
                        : "DRAFT ONLY: Not reviewed or approved for court filing. An authorized advocate must verify all facts, citations, and formatting before use.",
                "Normal", false, "4B5563", 18, 0, 140));
        b.append(paragraph("Signature: ___________________________________     Date: __________________",
                "Normal", false, "111827", 20, 160, 60));
        b.append(paragraph("Name / Enrolment No.: ________________________     Place: _________________",
                "Normal", false, "111827", 20, 40, 80));

        // A4 page setup with 1-inch margins and linked header/footer
        b.append("<w:sectPr>")
         .append("<w:headerReference w:type=\"default\" r:id=\"rIdHdr1\"/>")
         .append("<w:footerReference w:type=\"default\" r:id=\"rIdFtr1\"/>")
         .append("<w:pgSz w:w=\"11906\" w:h=\"16838\"/>")
         .append("<w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\"")
         .append(" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/>")
         .append("</w:sectPr>");
        b.append("</w:body></w:document>");
        return b.toString();
    }

    private String metadataTable(List<Map.Entry<String, String>> rows) {
        StringBuilder b = new StringBuilder();
        b.append("<w:tbl><w:tblPr>")
         .append("<w:tblW w:w=\"9026\" w:type=\"dxa\"/>")
         .append("<w:tblBorders>")
         .append(tableBorders("CBD5E1"))
         .append("</w:tblBorders></w:tblPr>");
        for (Map.Entry<String, String> row : rows) {
            b.append("<w:tr>");
            b.append(cell(row.getKey(), 2800, "F1F5F9", true, "1E293B", 18));
            b.append(cell(row.getValue(), 6226, "FFFFFF", false, "111827", 18));
            b.append("</w:tr>");
        }
        b.append("</w:tbl>");
        return b.toString();
    }

    private String sourceRefsTable(List<ExportRef> refs) {
        StringBuilder b = new StringBuilder();
        b.append("<w:tbl><w:tblPr>")
         .append("<w:tblW w:w=\"9026\" w:type=\"dxa\"/>")
         .append("<w:tblBorders>")
         .append(tableBorders("CBD5E1"))
         .append("</w:tblBorders></w:tblPr>");
        b.append("<w:tr>")
         .append(cell("Document", 1700, "1B2A4A", true, "FFFFFF", 16))
         .append(cell("Loc", 1100, "1B2A4A", true, "FFFFFF", 16))
         .append(cell("Verification", 1700, "1B2A4A", true, "FFFFFF", 16))
         .append(cell("Status", 1200, "1B2A4A", true, "FFFFFF", 16))
         .append(cell("Excerpt", 3326, "1B2A4A", true, "FFFFFF", 16))
         .append("</w:tr>");
        for (ExportRef ref : refs) {
            b.append("<w:tr>")
             .append(cell(safe(ref.documentId()), 1700, "FFFFFF", false, "111827", 16))
             .append(cell(safe(ref.location()), 1100, "FFFFFF", false, "111827", 16))
             .append(cell(safe(ref.verification()), 1700, "FFFFFF", false, "111827", 16))
             .append(cell(safe(ref.availability()), 1200, "FFFFFF", false, "111827", 16))
             .append(cell(safe(ref.excerpt()), 3326, "FFFFFF", false, "374151", 16))
             .append("</w:tr>");
        }
        b.append("</w:tbl>");
        return b.toString();
    }

    private String cell(String text, int widthTwips, String fill, boolean bold, String color, int halfPts) {
        return "<w:tc><w:tcPr><w:tcW w:w=\"" + widthTwips + "\" w:type=\"dxa\"/>"
                + "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"" + fill + "\"/>"
                + "<w:tcMar><w:top w:w=\"60\" w:type=\"dxa\"/><w:left w:w=\"100\" w:type=\"dxa\"/>"
                + "<w:bottom w:w=\"60\" w:type=\"dxa\"/><w:right w:w=\"100\" w:type=\"dxa\"/></w:tcMar>"
                + "</w:tcPr><w:p><w:pPr><w:spacing w:after=\"0\"/></w:pPr>"
                + run(text, bold, color, halfPts) + "</w:p></w:tc>";
    }

    private String tableBorders(String color) {
        return "<w:top w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"" + color + "\"/>"
                + "<w:left w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"" + color + "\"/>"
                + "<w:bottom w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"" + color + "\"/>"
                + "<w:right w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"" + color + "\"/>"
                + "<w:insideH w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"" + color + "\"/>"
                + "<w:insideV w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"" + color + "\"/>";
    }

    private String headerXml(String letterhead, String title, String statusBanner, boolean approved) {
        String brand = letterhead == null || letterhead.isBlank() ? "VAKEELDESK" : letterhead;
        String color = approved ? "166534" : "92400E";
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:hdr xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:p><w:pPr><w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"4\" w:color=\"CBD5E1\"/></w:pBdr>"
                + "<w:spacing w:after=\"40\"/></w:pPr>"
                + run(brand + "  |  " + safe(title) + "  —  ", true, "1B2A4A", 16)
                + run(approved ? "APPROVED" : "UNAPPROVED DRAFT", true, color, 16)
                + "</w:p></w:hdr>";
    }

    private String footerXml(boolean approved) {
        String label = approved
                ? "Confidential Legal Work Product  |  Page "
                : "DRAFT — REVIEW REQUIRED BEFORE FILING  |  Page ";
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:ftr xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:p><w:pPr><w:pBdr><w:top w:val=\"single\" w:sz=\"4\" w:space=\"4\" w:color=\"CBD5E1\"/></w:pBdr>"
                + "<w:jc w:val=\"center\"/><w:spacing w:after=\"0\"/></w:pPr>"
                + run(label, false, "64748B", 16)
                + "<w:fldSimple w:instr=\" PAGE \"><w:r><w:rPr><w:color w:val=\"64748B\"/><w:sz w:val=\"16\"/></w:rPr><w:t>1</w:t></w:r></w:fldSimple>"
                + run(" of ", false, "64748B", 16)
                + "<w:fldSimple w:instr=\" NUMPAGES \"><w:r><w:rPr><w:color w:val=\"64748B\"/><w:sz w:val=\"16\"/></w:rPr><w:t>1</w:t></w:r></w:fldSimple>"
                + "</w:p></w:ftr>";
    }

    private String shadedParagraph(String text, String fill, String color, boolean bold, int halfPts) {
        return "<w:p><w:pPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"" + fill + "\"/>"
                + "<w:spacing w:before=\"0\" w:after=\"140\"/><w:jc w:val=\"center\"/></w:pPr>"
                + run(text, bold, color, halfPts) + "</w:p>";
    }

    private String paragraph(String text, String style, boolean bold, String color, int halfPts,
                             int before, int after) {
        return "<w:p><w:pPr><w:pStyle w:val=\"" + style + "\"/>"
                + "<w:spacing w:before=\"" + before + "\" w:after=\"" + after + "\" w:line=\"276\" w:lineRule=\"auto\"/></w:pPr>"
                + run(text, bold, color, halfPts) + "</w:p>";
    }

    private String emptyParagraph() {
        return "<w:p><w:pPr><w:spacing w:after=\"60\"/></w:pPr></w:p>";
    }

    private String run(String text, boolean bold, String color, int halfPts) {
        StringBuilder rPr = new StringBuilder();
        rPr.append("<w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\" w:cs=\"Noto Sans\" w:eastAsia=\"Noto Sans\"/>");
        if (bold) rPr.append("<w:b/>");
        rPr.append("<w:color w:val=\"").append(color).append("\"/>");
        rPr.append("<w:sz w:val=\"").append(halfPts).append("\"/>");
        rPr.append("<w:szCs w:val=\"").append(halfPts).append("\"/>");
        return "<w:r><w:rPr>" + rPr + "</w:rPr><w:t xml:space=\"preserve\">" + xmlEscape(text) + "</w:t></w:r>";
    }

    private String stylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Normal\"/></w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading2\"><w:name w:val=\"heading 2\"/><w:basedOn w:val=\"Normal\"/></w:style>"
                + "</w:styles>";
    }

    private String contentTypesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                + "<Override PartName=\"/word/header1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml\"/>"
                + "<Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                + "</Types>";
    }

    private String rootRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                + "</Relationships>";
    }

    private String documentRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rIdStyles\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                + "<Relationship Id=\"rIdHdr1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/header\" Target=\"header1.xml\"/>"
                + "<Relationship Id=\"rIdFtr1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer1.xml\"/>"
                + "</Relationships>";
    }

    private static void writeEntry(ZipOutputStream zip, String name, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    static String xmlEscape(String input) {
        if (input == null || input.isEmpty()) return "";
        StringBuilder out = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') continue;
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }
}
