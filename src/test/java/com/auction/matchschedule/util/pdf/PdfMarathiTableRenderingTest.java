package com.auction.matchschedule.util.pdf;

import java.awt.Color;
import java.awt.font.GlyphVector;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;

import org.openpdf.text.pdf.GlyphLayoutManager;
import org.openpdf.text.pdf.GlyphLayoutFontManager;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfMarathiTableRenderingTest {

    // ==========================================
    // 1. FONT RESOURCE CONFIGURATION
    // ==========================================

    private static final String REGULAR_FONT_PATH =
            "/fonts/NotoSansDevanagari-Regular.ttf";

    private static final String BOLD_FONT_PATH =
            "/fonts/NotoSansDevanagari-Bold.ttf";

    // ==========================================
    // 2. PDF OUTPUT CONFIGURATION
    // ==========================================

    private static final Path OUTPUT_PATH =
            Path.of(
                    "target",
                    "pdf-tests",
                    "marathi-table-rendering-test.pdf"
            );

    // ==========================================
    // 3. COLOUR CONFIGURATION
    // ==========================================

    private static final Color NAVY =
            new Color(16, 24, 44);

    private static final Color GOLD =
            new Color(198, 165, 76);

    private static final Color LIGHT_BACKGROUND =
            new Color(252, 250, 242);

    private static final Color ALTERNATE_BACKGROUND =
            new Color(240, 236, 225);

    // ==========================================
    // 4. CELL CONFIGURATION
    // ==========================================

    private static final float CELL_PADDING = 8f;

    private static final float LINE_HEIGHT_FACTOR = 1.6f;

    // ==========================================
    // 5. MAIN TABLE RENDERING TEST
    // ==========================================

    @Test
    void generateMarathiTableRenderingTestPdf()
            throws Exception {

        Files.createDirectories(
                OUTPUT_PATH.getParent()
        );

        GlyphLayoutManager layoutManager =
                new GlyphLayoutManager();

        layoutManager.setWriteActualText(true);

        layoutManager.setDefaultFontOptions(
                new GlyphLayoutFontManager.FontOptions()
                        .setKerningOn()
                        .setLigaturesOn()
                        .setRunDirectionLtr()
        );

        Font regularFont = loadFont(
                layoutManager,
                REGULAR_FONT_PATH,
                12f
        );

        Font boldFont = loadFont(
                layoutManager,
                BOLD_FONT_PATH,
                16f
        );

        assertTrue(
                layoutManager.supportsFont(
                        regularFont.getBaseFont()
                )
        );

        assertTrue(
                layoutManager.supportsFont(
                        boldFont.getBaseFont()
                )
        );

        Document document =
                new Document(
                        PageSize.A4,
                        36f,
                        36f,
                        36f,
                        36f
                );

        try (OutputStream outputStream =
                Files.newOutputStream(OUTPUT_PATH)) {

            PdfWriter.getInstance(
                    document,
                    outputStream
            );

            document.open();

            try {

                addTournamentHeader(
                        document,
                        layoutManager,
                        boldFont
                );

                addParticipatingTeams(
                        document,
                        layoutManager,
                        regularFont
                );

                addFixtureTable(
                        document,
                        layoutManager,
                        regularFont
                );

                addEnglishCompatibilityTest(
                        document
                );

            } finally {

                document.close();
            }
        }

        assertTrue(
                Files.exists(OUTPUT_PATH)
        );

        assertTrue(
                Files.size(OUTPUT_PATH) > 0
        );

        System.out.println(
                "Marathi table test PDF generated: "
                        + OUTPUT_PATH.toAbsolutePath()
        );
    }

    // ==========================================
    // 6. TOURNAMENT HEADER
    // ==========================================

    private void addTournamentHeader(
            Document document,
            GlyphLayoutManager layoutManager,
            Font boldFont) throws Exception {

        float tableWidth =
                document.right() - document.left();

        PdfPTable table =
                new PdfPTable(1);

        table.setTotalWidth(tableWidth);

        table.setLockedWidth(true);

        table.setSpacingAfter(12f);

        PdfPCell englishTitle =
                createEnglishCell(
                        "MARATHI TABLE RENDERING TEST",
                        true,
                        14f,
                        GOLD,
                        NAVY
                );

        table.addCell(englishTitle);

        PdfPCell marathiTitle =
                createShapedCell(
                        layoutManager,
                        boldFont,
                        "ज्ञानप्रबोधिनी पालक शिक्षक "
                                + "क्रीडा महोत्सव २०२६-२७",
                        18f,
                        tableWidth,
                        GOLD,
                        NAVY,
                        Element.ALIGN_CENTER
                );

        table.addCell(marathiTitle);

        table.addCell(
                createShapedCell(
                        layoutManager,
                        boldFont,
                        "क्रिकेट स्पर्धा",
                        16f,
                        tableWidth,
                        Color.WHITE,
                        NAVY,
                        Element.ALIGN_CENTER
                )
        );

        document.add(table);
    }

    // ==========================================
    // 7. PARTICIPATING TEAMS TABLE
    // ==========================================

    private void addParticipatingTeams(
            Document document,
            GlyphLayoutManager layoutManager,
            Font regularFont) throws Exception {

        float tableWidth =
                document.right() - document.left();

        float[] widths = {
                tableWidth * 0.12f,
                tableWidth * 0.68f,
                tableWidth * 0.20f
        };

        PdfPTable table =
                new PdfPTable(3);

        table.setTotalWidth(widths);

        table.setLockedWidth(true);

        table.setSplitRows(false);

        table.setHeaderRows(1);

        table.setSpacingAfter(15f);

        table.addCell(createHeaderCell("No."));

        table.addCell(createHeaderCell("Team Name"));

        table.addCell(createHeaderCell("Code"));

        String[][] teams = {

                {"रोहित रॉयल्स", "RR"},

                {"द्रविड चॅलेंजर्स", "DC"},

                {"रैना रेंजर्स", "RRJ"},

                {"कोहली किंग", "KK"},

                {"कपिल देव वॉरियर्स", "KDW"},

                {"गंभीर ग्लॅडिएटर्स", "GG"},

                {"सचिन स्ट्रायकर्स", "SS"},

                {"सेहवाग मॅशर्स", "SM"},

                {"हार्दिक हरिकेन्स", "HH"},

                {"युवराज वॉरियर्स", "YW"},

                {"जडेजा लायन्स", "JL"},

                {"सूर्यकुमार यादव पँथर्स", "SKY"},

                {"धोनी सुपर किंग", "DSK"},

                {"गांगुली टायगर्स", "GT"},

                {"गावस्कर वॉरियर्स", "GW"},

                {"बुमराह ब्लास्टर्स", "BB"}
        };

        for (int i = 0; i < teams.length; i++) {

            Color background =
                    i % 2 == 0
                            ? LIGHT_BACKGROUND
                            : ALTERNATE_BACKGROUND;

            table.addCell(
                    createEnglishCell(
                            String.valueOf(i + 1),
                            true,
                            11f,
                            NAVY,
                            background
                    )
            );

            table.addCell(
                    createShapedCell(
                            layoutManager,
                            regularFont,
                            teams[i][0],
                            12f,
                            widths[1],
                            NAVY,
                            background,
                            Element.ALIGN_LEFT
                    )
            );

            table.addCell(
                    createEnglishCell(
                            teams[i][1],
                            true,
                            11f,
                            NAVY,
                            background
                    )
            );
        }

        document.add(table);
    }

    // ==========================================
    // 8. MATCH FIXTURE TABLE
    // ==========================================

    private void addFixtureTable(
            Document document,
            GlyphLayoutManager layoutManager,
            Font regularFont) throws Exception {

        document.add(
                new Paragraph(
                        "FIXTURE TABLE - WRAPPING "
                                + "AND PAGINATION TEST"
                )
        );

        float tableWidth =
                document.right() - document.left();

        float[] widths = {
                tableWidth * 0.10f,
                tableWidth * 0.29f,
                tableWidth * 0.08f,
                tableWidth * 0.29f,
                tableWidth * 0.24f
        };

        PdfPTable table =
                new PdfPTable(5);

        table.setTotalWidth(widths);

        table.setLockedWidth(true);

        table.setHeaderRows(1);

        table.setSplitRows(false);

        table.setSpacingBefore(8f);

        table.setSpacingAfter(12f);

        table.addCell(createHeaderCell("Match"));

        table.addCell(createHeaderCell("Home Team"));

        table.addCell(createHeaderCell("VS"));

        table.addCell(createHeaderCell("Away Team"));

        table.addCell(createHeaderCell("Time"));

        String[][] fixtures = {

                {
                        "रोहित रॉयल्स",
                        "द्रविड चॅलेंजर्स"
                },

                {
                        "सूर्यकुमार यादव पँथर्स",
                        "हार्दिक हरिकेन्स"
                },

                {
                        "कपिल देव वॉरियर्स",
                        "गंभीर ग्लॅडिएटर्स"
                },

                {
                        "गावस्कर वॉरियर्स",
                        "बुमराह ब्लास्टर्स"
                },

                {
                        "Group A - रोहित रॉयल्स (RR)",
                        "Group B - सचिन स्ट्रायकर्स (SS)"
                }
        };

        // Repeat sample rows to test pagination.

        for (int i = 0; i < 25; i++) {

            String[] fixture =
                    fixtures[i % fixtures.length];

            Color background =
                    i % 2 == 0
                            ? LIGHT_BACKGROUND
                            : ALTERNATE_BACKGROUND;

            table.addCell(
                    createEnglishCell(
                            String.valueOf(i + 1),
                            true,
                            10f,
                            GOLD,
                            NAVY
                    )
            );

            table.addCell(
                    createShapedCell(
                            layoutManager,
                            regularFont,
                            fixture[0],
                            12f,
                            widths[1],
                            NAVY,
                            background,
                            Element.ALIGN_CENTER
                    )
            );

            table.addCell(
                    createEnglishCell(
                            "VS",
                            true,
                            10f,
                            NAVY,
                            background
                    )
            );

            table.addCell(
                    createShapedCell(
                            layoutManager,
                            regularFont,
                            fixture[1],
                            12f,
                            widths[3],
                            NAVY,
                            background,
                            Element.ALIGN_CENTER
                    )
            );

            table.addCell(
                    createEnglishCell(
                            "07:00 AM\n08:00 AM",
                            false,
                            10f,
                            NAVY,
                            background
                    )
            );
        }

        document.add(table);
    }

    // ==========================================
    // 9. ENGLISH COMPATIBILITY TEST
    // ==========================================

    private void addEnglishCompatibilityTest(
            Document document) throws Exception {

        document.add(
                new Paragraph(
                        "ENGLISH COMPATIBILITY TEST"
                )
        );

        PdfPTable table =
                new PdfPTable(2);

        table.setWidthPercentage(100f);

        table.setSpacingBefore(8f);

        table.addCell(
                createHeaderCell("Description")
        );

        table.addCell(
                createHeaderCell("Value")
        );

        table.addCell(
                createEnglishCell(
                        "League Matches",
                        false,
                        11f,
                        NAVY,
                        LIGHT_BACKGROUND
                )
        );

        table.addCell(
                createEnglishCell(
                        "24",
                        true,
                        11f,
                        NAVY,
                        LIGHT_BACKGROUND
                )
        );

        table.addCell(
                createEnglishCell(
                        "Playoff Matches",
                        false,
                        11f,
                        NAVY,
                        ALTERNATE_BACKGROUND
                )
        );

        table.addCell(
                createEnglishCell(
                        "7",
                        true,
                        11f,
                        NAVY,
                        ALTERNATE_BACKGROUND
                )
        );

        document.add(table);
    }

    // ==========================================
    // 10. CREATE STANDARD HEADER CELL
    // ==========================================

    private PdfPCell createHeaderCell(
            String text) {

        return createEnglishCell(
                text,
                true,
                11f,
                Color.WHITE,
                NAVY
        );
    }

    // ==========================================
    // 11. CREATE STANDARD ENGLISH CELL
    // ==========================================

    private PdfPCell createEnglishCell(
            String text,
            boolean bold,
            float fontSize,
            Color textColor,
            Color background) {

        Font font =
                new Font(
                        Font.HELVETICA,
                        fontSize,
                        bold ? Font.BOLD : Font.NORMAL,
                        textColor
                );

        PdfPCell cell =
                new PdfPCell(
                        new Phrase(text, font)
                );

        cell.setHorizontalAlignment(
                Element.ALIGN_CENTER
        );

        cell.setVerticalAlignment(
                Element.ALIGN_MIDDLE
        );

        cell.setPadding(CELL_PADDING);

        cell.setBackgroundColor(background);

        cell.setBorderColor(GOLD);

        cell.setBorderWidth(0.6f);

        return cell;
    }

    // ==========================================
    // 12. CREATE SHAPED MARATHI CELL
    // ==========================================

    private PdfPCell createShapedCell(
            GlyphLayoutManager layoutManager,
            Font font,
            String text,
            float fontSize,
            float cellWidth,
            Color textColor,
            Color background,
            int alignment) {

        float availableWidth =
                cellWidth - (CELL_PADDING * 2);

        List<String> lines =
                wrapText(
                        layoutManager,
                        font,
                        fontSize,
                        text,
                        availableWidth
                );

        float lineHeight =
                fontSize * LINE_HEIGHT_FACTOR;

        float requiredHeight =
                lines.size() * lineHeight
                        + CELL_PADDING * 2;

        PdfPCell cell =
                new PdfPCell();

        cell.setPadding(CELL_PADDING);

        cell.setMinimumHeight(requiredHeight);

        cell.setBackgroundColor(background);

        cell.setBorderColor(GOLD);

        cell.setBorderWidth(0.6f);

        cell.setCellEvent(
                (pdfCell, position, canvases) ->
                        drawShapedCellText(
                                layoutManager,
                                font,
                                fontSize,
                                lines,
                                lineHeight,
                                position,
                                canvases,
                                textColor,
                                alignment
                        )
        );

        return cell;
    }

    // ==========================================
    // 13. WRAP TEXT USING SHAPED GLYPH WIDTH
    // ==========================================

    private List<String> wrapText(
            GlyphLayoutManager layoutManager,
            Font font,
            float fontSize,
            String text,
            float maxWidth) {

        List<String> lines =
                new ArrayList<>();

        if (text == null || text.isBlank()) {

            lines.add("");

            return lines;
        }

        String[] words =
                text.trim().split("\\s+");

        String currentLine = "";

        for (String word : words) {

            String candidate =
                    currentLine.isEmpty()
                            ? word
                            : currentLine + " " + word;

            float width =
                    calculateTextWidth(
                            layoutManager,
                            font,
                            fontSize,
                            candidate
                    );

            if (width > maxWidth
                    && !currentLine.isEmpty()) {

                lines.add(currentLine);

                currentLine = word;

            } else {

                currentLine = candidate;
            }
        }

        if (!currentLine.isEmpty()) {

            lines.add(currentLine);
        }

        return lines;
    }

    // ==========================================
    // 14. CALCULATE SHAPED TEXT WIDTH
    // ==========================================

    private float calculateTextWidth(
            GlyphLayoutManager layoutManager,
            Font font,
            float fontSize,
            String text) {

        if (text == null || text.isEmpty()) {

            return 0f;
        }

        GlyphVector glyphVector =
                layoutManager.computeGlyphVector(
                        font.getBaseFont(),
                        fontSize,
                        text
                );

        return (float) glyphVector
                .getGlyphPosition(
                        glyphVector.getNumGlyphs()
                )
                .getX();
    }

    // ==========================================
    // 15. DRAW SHAPED TEXT INSIDE PDF CELL
    // ==========================================

    private void drawShapedCellText(
            GlyphLayoutManager layoutManager,
            Font font,
            float fontSize,
            List<String> lines,
            float lineHeight,
            Rectangle position,
            PdfContentByte[] canvases,
            Color textColor,
            int alignment) {

        PdfContentByte canvas =
                canvases[PdfPTable.TEXTCANVAS];

        float contentHeight =
                lines.size() * lineHeight;

        float top =
                position.getBottom()
                        + (position.getHeight()
                        + contentHeight) / 2f;

        float y =
                top - (lineHeight + fontSize) / 2f;

        canvas.saveState();

        try {

            canvas.beginText();

            try {

                canvas.setFontAndSize(
                        font.getBaseFont(),
                        fontSize
                );

                canvas.setColorFill(textColor);

                for (String line : lines) {

                    float textWidth =
                            calculateTextWidth(
                                    layoutManager,
                                    font,
                                    fontSize,
                                    line
                            );

                    float x =
                            position.getLeft()
                                    + CELL_PADDING;

                    if (alignment
                            == Element.ALIGN_CENTER) {

                        x = position.getLeft()
                                + (position.getWidth()
                                - textWidth) / 2f;

                    } else if (alignment
                            == Element.ALIGN_RIGHT) {

                        x = position.getRight()
                                - CELL_PADDING
                                - textWidth;
                    }

                    canvas.setTextMatrix(x, y);

                    if (!line.isEmpty()) {

                        layoutManager.showText(
                                canvas,
                                font.getBaseFont(),
                                fontSize,
                                line
                        );
                    }

                    y -= lineHeight;
                }

            } finally {

                canvas.endText();
            }

        } finally {

            canvas.restoreState();
        }
    }

    // ==========================================
    // 16. LOAD FONT FROM CLASSPATH
    // ==========================================

    private Font loadFont(
            GlyphLayoutManager layoutManager,
            String resourcePath,
            float fontSize) throws Exception {

        try (InputStream inputStream =
                getClass().getResourceAsStream(
                        resourcePath
                )) {

            if (inputStream == null) {

                throw new IllegalStateException(
                        "Font resource not found: "
                                + resourcePath
                );
            }

            String fontName =
                    resourcePath.substring(
                            resourcePath.lastIndexOf('/') + 1
                    );

            return layoutManager.loadFont(
                    fontName,
                    inputStream,
                    fontSize
            );
        }
    }
}