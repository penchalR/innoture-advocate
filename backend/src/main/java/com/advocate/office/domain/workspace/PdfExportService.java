package com.advocate.office.domain.workspace;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;
import org.springframework.stereotype.Service;

/**
 * Phase 6 (DEF-020): Apache PDFBox 3.0.8 A4 PDF exporter for ASCII/Latin text.
 * Features: A4 (595.27x841.89 pt), 1-inch margins, letterhead header, metadata box,
 * unapproved-draft diagonal watermark, multi-page wrapping, source references, signature block,
 * and running "Page X of Y" footer stamped across every page.
 *
 * Fails closed (400 indic_pdf_renderer_unavailable) when text contains non-WinAnsi Indic
 * scripts (Telugu, Hindi/Devanagari, Tamil, Kannada, Malayalam, etc.) because PDFBox alone
 * cannot perform OpenType GSUB/GPOS conjunct shaping. Users should export .docx/.txt/.md for
 * Indic content until HarfBuzz/LibreOffice rendering is approved.
 */
@Service
public class PdfExportService {

    private static final float MARGIN = 60f;
    private static final float PAGE_W = PDRectangle.A4.getWidth();
    private static final float PAGE_H = PDRectangle.A4.getHeight();
    private static final float CONTENT_W = PAGE_W - 2 * MARGIN;
    private static final float TOP_Y = PAGE_H - MARGIN - 24f;
    private static final float BOTTOM_Y = MARGIN + 24f;
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DocxExportService docxExporter;
    private final LibreOfficePdfRenderer libreOfficeRenderer;

    @org.springframework.beans.factory.annotation.Autowired
    public PdfExportService(DocxExportService docxExporter, LibreOfficePdfRenderer libreOfficeRenderer) {
        this.docxExporter = docxExporter;
        this.libreOfficeRenderer = libreOfficeRenderer;
    }

    public byte[] render(DocxExportService.ExportPayload p) {
        if (!isLatinEncodable(p)) {
            // Route Indic/complex scripts (Telugu, Hindi, Tamil, Kannada, Malayalam) through
            // LibreOffice headless + SIL OFL Noto fonts (fails closed 503 if not installed).
            return libreOfficeRenderer.convertDocxToPdf(docxExporter.render(p));
        }

        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        boolean approved = "APPROVED".equalsIgnoreCase(p.status());

        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Cursor c = new Cursor(doc, regular, bold, p, approved);
            c.newPage();

            // Status banner
            float bannerH = 22f;
            c.ensureSpace(bannerH + 14f);
            c.cs.setNonStrokingColor(approved ? 0.90f : 0.99f, approved ? 0.96f : 0.95f, approved ? 0.92f : 0.78f);
            c.cs.addRect(MARGIN, c.y - bannerH, CONTENT_W, bannerH);
            c.cs.fill();
            c.cs.setNonStrokingColor(approved ? 0.09f : 0.57f, approved ? 0.40f : 0.25f, approved ? 0.20f : 0.05f);
            String banner = approved
                    ? "APPROVED — VERSION " + p.version()
                    : "UNAPPROVED DRAFT (v" + p.version() + ") — ADVOCATE REVIEW REQUIRED";
            c.writeLine(sanitizeForWinAnsi(banner), bold, 9.5f, MARGIN + 10f, c.y - 14.5f);
            c.y -= bannerH + 16f;

            // Title
            c.cs.setNonStrokingColor(0.11f, 0.16f, 0.29f);
            for (String line : wrap(sanitizeForWinAnsi(p.title()), bold, 16f, CONTENT_W)) {
                c.ensureSpace(22f);
                c.writeLine(line, bold, 16f, MARGIN, c.y - 14f);
                c.y -= 20f;
            }
            c.y -= 8f;

            // Metadata box (word-wrapped so long case numbers/titles never overflow the border)
            List<String> metaLines = new ArrayList<>();
            metaLines.addAll(wrap(sanitizeForWinAnsi(
                    "Kind: " + safe(p.docKind()) + " (" + safe(p.subType()) + ")    |    Language: "
                            + safe(p.language()).toUpperCase()), regular, 9f, CONTENT_W - 16f));
            metaLines.addAll(wrap(sanitizeForWinAnsi("Case Reference: " + safe(p.caseRef())),
                    regular, 9f, CONTENT_W - 16f));
            metaLines.addAll(wrap(sanitizeForWinAnsi(
                    "Version: v" + p.version() + "    |    Status: " + safe(p.status())
                            + "    |    Exported: " + OffsetDateTime.now().format(TS)),
                    regular, 9f, CONTENT_W - 16f));
            float boxH = metaLines.size() * 14f + 12f;
            c.ensureSpace(boxH + 12f);
            c.cs.setNonStrokingColor(0.95f, 0.96f, 0.98f);
            c.cs.addRect(MARGIN, c.y - boxH, CONTENT_W, boxH);
            c.cs.fill();
            c.cs.setStrokingColor(0.80f, 0.84f, 0.88f);
            c.cs.setLineWidth(0.6f);
            c.cs.addRect(MARGIN, c.y - boxH, CONTENT_W, boxH);
            c.cs.stroke();
            c.cs.setNonStrokingColor(0.15f, 0.20f, 0.28f);
            float my = c.y - 14f;
            for (String ml : metaLines) {
                c.writeLine(ml, regular, 9f, MARGIN + 8f, my);
                my -= 14f;
            }
            c.y -= boxH + 18f;

            // Sections
            int idx = 1;
            for (DocxExportService.ExportSection s : p.sections()) {
                c.ensureSpace(32f);
                c.cs.setNonStrokingColor(0.11f, 0.16f, 0.29f);
                c.writeLine(sanitizeForWinAnsi(idx + ". " + safe(s.heading())), bold, 11.5f, MARGIN, c.y - 11f);
                c.y -= 18f;
                c.cs.setNonStrokingColor(0.08f, 0.10f, 0.14f);
                String body = sanitizeForWinAnsi(safe(s.content()));
                for (String para : body.split("\\r?\\n")) {
                    List<String> lines = wrap(para.isEmpty() ? " " : para, regular, 10f, CONTENT_W);
                    for (String line : lines) {
                        c.ensureSpace(15f);
                        c.writeLine(line, regular, 10f, MARGIN, c.y - 10f);
                        c.y -= 14f;
                    }
                    c.y -= 3f;
                }
                c.y -= 8f;
                idx++;
            }

            // Warnings / missing info
            if (p.notesOrWarnings() != null && !p.notesOrWarnings().isEmpty()) {
                c.ensureSpace(28f);
                c.cs.setNonStrokingColor(0.57f, 0.25f, 0.05f);
                c.writeLine(sanitizeForWinAnsi(safe(p.notesHeading())), bold, 10.5f, MARGIN, c.y - 10f);
                c.y -= 16f;
                c.cs.setNonStrokingColor(0.22f, 0.25f, 0.32f);
                for (String item : p.notesOrWarnings()) {
                    for (String line : wrap("- " + sanitizeForWinAnsi(item), regular, 9f, CONTENT_W)) {
                        c.ensureSpace(14f);
                        c.writeLine(line, regular, 9f, MARGIN + 6f, c.y - 9f);
                        c.y -= 13f;
                    }
                }
                c.y -= 8f;
            }

            // Source references
            if (p.sourceRefs() != null && !p.sourceRefs().isEmpty()) {
                c.ensureSpace(30f);
                c.cs.setNonStrokingColor(0.11f, 0.16f, 0.29f);
                c.writeLine("Evidence & Source References", bold, 10.5f, MARGIN, c.y - 10f);
                c.y -= 16f;
                c.cs.setNonStrokingColor(0.20f, 0.24f, 0.30f);
                for (DocxExportService.ExportRef r : p.sourceRefs()) {
                    String refLine = r.documentId() + " | " + safe(r.location()) + " | "
                            + safe(r.verification()) + " | " + safe(r.availability());
                    for (String line : wrap(sanitizeForWinAnsi(refLine), bold, 8.5f, CONTENT_W)) {
                        c.ensureSpace(13f);
                        c.writeLine(line, bold, 8.5f, MARGIN + 4f, c.y - 8f);
                        c.y -= 12f;
                    }
                    if (r.excerpt() != null && !r.excerpt().isBlank()) {
                        for (String line : wrap("\"" + sanitizeForWinAnsi(r.excerpt()) + "\"",
                                regular, 8.5f, CONTENT_W - 12f)) {
                            c.ensureSpace(13f);
                            c.writeLine(line, regular, 8.5f, MARGIN + 12f, c.y - 8f);
                            c.y -= 11.5f;
                        }
                    }
                    c.y -= 4f;
                }
            }

            // Signature block
            c.ensureSpace(64f);
            c.y -= 14f;
            c.cs.setStrokingColor(0.80f, 0.84f, 0.88f);
            c.cs.moveTo(MARGIN, c.y);
            c.cs.lineTo(MARGIN + CONTENT_W, c.y);
            c.cs.stroke();
            c.y -= 16f;
            c.cs.setNonStrokingColor(0.11f, 0.16f, 0.29f);
            c.writeLine("Advocate Review & Verification", bold, 10f, MARGIN, c.y - 9f);
            c.y -= 16f;
            c.cs.setNonStrokingColor(0.25f, 0.28f, 0.34f);
            c.writeLine("Signature: ______________________________    Date: _________________", regular, 9f, MARGIN, c.y - 9f);
            c.y -= 16f;
            c.writeLine("Name / Enrolment No.: ___________________    Place: ________________", regular, 9f, MARGIN, c.y - 9f);
            c.closeCurrent();

            // Second pass: stamp Page X of Y footer + watermark across every page
            int total = doc.getNumberOfPages();
            for (int i = 0; i < total; i++) {
                PDPage page = doc.getPage(i);
                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                    if (!approved) {
                        PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
                        gs.setNonStrokingAlphaConstant(0.10f);
                        cs.setGraphicsStateParameters(gs);
                        cs.setNonStrokingColor(0.65f, 0.15f, 0.15f);
                        cs.beginText();
                        cs.setFont(bold, 38f);
                        cs.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(45), 140f, 210f));
                        cs.showText("UNAPPROVED DRAFT");
                        cs.endText();

                        PDExtendedGraphicsState opaque = new PDExtendedGraphicsState();
                        opaque.setNonStrokingAlphaConstant(1.0f);
                        cs.setGraphicsStateParameters(opaque);
                    }
                    // Header bar
                    String brand = (p.letterhead() == null || p.letterhead().isBlank())
                            ? "VAKEELDESK" : sanitizeForWinAnsi(p.letterhead());
                    cs.setStrokingColor(0.80f, 0.84f, 0.88f);
                    cs.setLineWidth(0.5f);
                    cs.moveTo(MARGIN, PAGE_H - MARGIN + 4f);
                    cs.lineTo(MARGIN + CONTENT_W, PAGE_H - MARGIN + 4f);
                    cs.stroke();
                    cs.setNonStrokingColor(0.11f, 0.16f, 0.29f);
                    cs.beginText();
                    cs.setFont(bold, 8.5f);
                    cs.newLineAtOffset(MARGIN, PAGE_H - MARGIN + 10f);
                    cs.showText(brand + "  |  " + (approved ? "APPROVED" : "UNAPPROVED DRAFT"));
                    cs.endText();

                    // Footer bar
                    cs.moveTo(MARGIN, MARGIN + 14f);
                    cs.lineTo(MARGIN + CONTENT_W, MARGIN + 14f);
                    cs.stroke();
                    String footerText = (approved ? "Confidential Legal Work Product" : "DRAFT - REVIEW REQUIRED BEFORE FILING")
                            + "   |   Page " + (i + 1) + " of " + total;
                    float fw = regular.getStringWidth(footerText) / 1000f * 8f;
                    cs.setNonStrokingColor(0.39f, 0.45f, 0.55f);
                    cs.beginText();
                    cs.setFont(regular, 8f);
                    cs.newLineAtOffset(MARGIN + (CONTENT_W - fw) / 2f, MARGIN + 2f);
                    cs.showText(footerText);
                    cs.endText();
                }
            }

            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to build PDF export", ex);
        }
    }

    static boolean isLatinEncodable(DocxExportService.ExportPayload p) {
        StringBuilder all = new StringBuilder();
        all.append(safe(p.letterhead())).append(' ').append(safe(p.title())).append(' ')
           .append(safe(p.caseRef())).append(' ').append(safe(p.notesHeading()));
        for (DocxExportService.ExportSection s : p.sections()) {
            all.append(' ').append(safe(s.heading())).append(' ').append(safe(s.content()));
        }
        if (p.notesOrWarnings() != null) {
            for (String w : p.notesOrWarnings()) all.append(' ').append(safe(w));
        }
        if (p.sourceRefs() != null) {
            for (DocxExportService.ExportRef r : p.sourceRefs()) {
                all.append(' ').append(safe(r.excerpt())).append(' ').append(safe(r.location()));
            }
        }
        for (int i = 0; i < all.length(); i++) {
            char ch = all.charAt(i);
            if (ch == '\n' || ch == '\r' || ch == '\t' || (ch >= 0x20 && ch <= 0xFF)
                    || ch == '\u2013' || ch == '\u2014' || ch == '\u2018' || ch == '\u2019'
                    || ch == '\u201C' || ch == '\u201D' || ch == '\u2022' || ch == '\u2026'
                    || ch == '\u20B9') {
                continue;
            }
            return false;
        }
        return true;
    }

    private static String sanitizeForWinAnsi(String s) {
        if (s == null) return "";
        return s.replace("\u2013", "-")
                .replace("\u2014", "--")
                .replace("\u2018", "'")
                .replace("\u2019", "'")
                .replace("\u201C", "\"")
                .replace("\u201D", "\"")
                .replace("\u2022", "-")
                .replace("\u2026", "...")
                .replace("\u20B9", "Rs.")
                .replace("\t", "    ");
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static List<String> wrap(String text, PDType1Font font, float size, float maxW) throws IOException {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            out.add("");
            return out;
        }
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            String candidate = line.isEmpty() ? w : line + " " + w;
            float cw = font.getStringWidth(candidate) / 1000f * size;
            if (cw <= maxW || line.isEmpty()) {
                line.setLength(0);
                line.append(candidate);
            } else {
                out.add(line.toString());
                line.setLength(0);
                line.append(w);
            }
        }
        if (!line.isEmpty()) {
            out.add(line.toString());
        }
        return out;
    }

    private static final class Cursor {
        final PDDocument doc;
        final PDType1Font regular;
        final PDType1Font bold;
        final DocxExportService.ExportPayload payload;
        final boolean approved;
        PDPageContentStream cs;
        float y;

        Cursor(PDDocument doc, PDType1Font regular, PDType1Font bold,
               DocxExportService.ExportPayload payload, boolean approved) {
            this.doc = doc;
            this.regular = regular;
            this.bold = bold;
            this.payload = payload;
            this.approved = approved;
        }

        void newPage() throws IOException {
            closeCurrent();
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = TOP_Y;
        }

        void ensureSpace(float needed) throws IOException {
            if (y - needed < BOTTOM_Y) {
                newPage();
            }
        }

        void writeLine(String text, PDType1Font font, float size, float x, float baselineY) throws IOException {
            cs.beginText();
            cs.setFont(font, size);
            cs.newLineAtOffset(x, baselineY);
            cs.showText(text);
            cs.endText();
        }

        void closeCurrent() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }
    }
}
