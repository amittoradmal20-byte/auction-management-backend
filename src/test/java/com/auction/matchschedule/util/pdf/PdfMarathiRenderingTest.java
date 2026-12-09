package com.auction.matchschedule.util.pdf;

import java.awt.Color;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;

import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.GlyphLayoutManager;
import org.openpdf.text.pdf.GlyphLayoutFontManager;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfWriter;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfMarathiRenderingTest {

    // ==========================================
    // 1. FONT RESOURCE CONFIGURATION
    // ==========================================

    private static final String REGULAR_FONT_PATH =
            "/fonts/NotoSansDevanagari-Regular.ttf";

    private static final String BOLD_FONT_PATH =
            "/fonts/NotoSansDevanagari-Bold.ttf";

    // ==========================================
    // 2. TEST PDF OUTPUT CONFIGURATION
    // ==========================================

    private static final Path OUTPUT_PATH =
            Path.of(
                    "target",
                    "pdf-tests",
                    "marathi-rendering-test.pdf"
            );

    // ==========================================
    // 3. MARATHI RENDERING TEST
    // ==========================================

    @Test
    void generateMarathiRenderingTestPdf()
            throws Exception {

        Files.createDirectories(
                OUTPUT_PATH.getParent()
        );

        GlyphLayoutManager layoutManager =
                new GlyphLayoutManager();

        layoutManager.setWriteActualText(true);

        GlyphLayoutFontManager.FontOptions options =
                new GlyphLayoutFontManager.FontOptions()
                        .setKerningOn()
                        .setLigaturesOn()
                        .setRunDirectionLtr();

        layoutManager.setDefaultFontOptions(options);

        Font regularFont = loadFont(
                layoutManager,
                REGULAR_FONT_PATH,
                14f
        );

        Font boldFont = loadFont(
                layoutManager,
                BOLD_FONT_PATH,
                18f
        );

        assertTrue(
                layoutManager.supportsFont(
                        regularFont.getBaseFont()
                ),
                "Regular font must support glyph layout"
        );

        assertTrue(
                layoutManager.supportsFont(
                        boldFont.getBaseFont()
                ),
                "Bold font must support glyph layout"
        );

        Document document =
                new Document(PageSize.A4);

        try (OutputStream outputStream =
                Files.newOutputStream(OUTPUT_PATH)) {

            PdfWriter writer =
                    PdfWriter.getInstance(
                            document,
                            outputStream
                    );

            document.open();

            try {

                document.add(
                        new Paragraph(
                                "Marathi PDF Rendering Test"
                        )
                );

                PdfContentByte canvas =
                        writer.getDirectContent();

                // ==================================
                // 4. BOLD TOURNAMENT TITLE
                // ==================================

                drawText(
                        canvas,
                        layoutManager,
                        boldFont,
                        18f,
                        40f,
                        750f,
                        "ज्ञानप्रबोधिनी पालक शिक्षक"
                );

                drawText(
                        canvas,
                        layoutManager,
                        boldFont,
                        18f,
                        40f,
                        720f,
                        "क्रीडा महोत्सव २०२६-२७"
                );

                drawText(
                        canvas,
                        layoutManager,
                        boldFont,
                        18f,
                        40f,
                        690f,
                        "क्रिकेट स्पर्धा"
                );

                // ==================================
                // 5. REGULAR MARATHI TEAM NAMES
                // ==================================

                String[] teamNames = {

                        "रोहित रॉयल्स",

                        "द्रविड चॅलेंजर्स",

                        "रैना रेंजर्स",

                        "कोहली किंग",

                        "कपिल देव वॉरियर्स",

                        "गंभीर ग्लॅडिएटर्स",

                        "सचिन स्ट्रायकर्स",

                        "सेहवाग मॅशर्स",

                        "हार्दिक हरिकेन्स",

                        "युवराज वॉरियर्स",

                        "जडेजा लायन्स",

                        "सूर्यकुमार यादव पँथर्स",

                        "धोनी सुपर किंग",

                        "गांगुली टायगर्स",

                        "गावस्कर वॉरियर्स",

                        "बुमराह ब्लास्टर्स"
                };

                float y = 640f;

                for (String teamName : teamNames) {

                    drawText(
                            canvas,
                            layoutManager,
                            regularFont,
                            14f,
                            40f,
                            y,
                            teamName
                    );

                    y -= 24f;
                }

                // ==================================
                // 6. MIXED LANGUAGE TEST
                // ==================================

                drawText(
                        canvas,
                        layoutManager,
                        regularFont,
                        14f,
                        40f,
                        220f,
                        "Group A - रोहित रॉयल्स (RR)"
                );

                // ==================================
                // 7. EXISTING ENGLISH FONT TEST
                // ==================================

                BaseFont englishFont =
                        BaseFont.createFont(
                                BaseFont.HELVETICA,
                                BaseFont.WINANSI,
                                BaseFont.NOT_EMBEDDED
                        );

                canvas.saveState();

                try {

                    canvas.beginText();

                    try {

                        canvas.setFontAndSize(
                                englishFont,
                                14f
                        );

                        canvas.setColorFill(
                                Color.BLACK
                        );

                        canvas.setTextMatrix(
                                40f,
                                180f
                        );

                        canvas.showText(
                                "Complete Match Schedule"
                        );

                    } finally {

                        canvas.endText();
                    }

                } finally {

                    canvas.restoreState();
                }

            } finally {

                document.close();
            }
        }

        // ==========================================
        // 8. VERIFY GENERATED PDF
        // ==========================================

        assertTrue(
                Files.exists(OUTPUT_PATH),
                "Test PDF must exist"
        );

        assertTrue(
                Files.size(OUTPUT_PATH) > 0,
                "Test PDF must not be empty"
        );

        System.out.println(
                "Marathi test PDF generated: "
                        + OUTPUT_PATH.toAbsolutePath()
        );
    }

    // ==========================================
    // 9. LOAD FONT USING GLYPH LAYOUT MANAGER
    // ==========================================

    private Font loadFont(
            GlyphLayoutManager layoutManager,
            String resourcePath,
            float size) throws Exception {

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
                    size
            );
        }
    }

    // ==========================================
    // 10. DRAW SHAPED UNICODE TEXT
    // ==========================================

    private void drawText(
            PdfContentByte canvas,
            GlyphLayoutManager layoutManager,
            Font font,
            float fontSize,
            float x,
            float y,
            String text) {

        canvas.saveState();

        try {

            canvas.beginText();

            try {

                canvas.setFontAndSize(
                        font.getBaseFont(),
                        fontSize
                );

                canvas.setColorFill(
                        Color.BLACK
                );

                canvas.setTextMatrix(x, y);

                layoutManager.showText(
                        canvas,
                        font.getBaseFont(),
                        fontSize,
                        text
                );

            } finally {

                canvas.endText();
            }

        } finally {

            canvas.restoreState();
        }
    }
}