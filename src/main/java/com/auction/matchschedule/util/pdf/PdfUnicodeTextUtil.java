package com.auction.matchschedule.util.pdf;

import java.awt.Color;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Rectangle;

import org.openpdf.text.pdf.GlyphLayoutManager;
import org.openpdf.text.pdf.GlyphLayoutFontManager;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;

public final class PdfUnicodeTextUtil {

    // ==========================================
    // 1. FONT RESOURCE CONFIGURATION
    // ==========================================

    private static final String REGULAR_FONT_PATH =
            "/fonts/NotoSansDevanagari-Regular.ttf";

    private static final String BOLD_FONT_PATH =
            "/fonts/NotoSansDevanagari-Bold.ttf";

    // ==========================================
    // 2. DEFAULT CONFIGURATION
    // ==========================================

    private static final float DEFAULT_PADDING = 6f;

    private static final float LINE_HEIGHT_FACTOR = 1.6f;

    private static final float MIN_FONT_SIZE = 6f;

    private static final float FONT_SIZE_STEP = 0.5f;

    // ==========================================
    // 3. DOCUMENT-SCOPED FONT CONFIGURATION
    // ==========================================

    private final GlyphLayoutManager layoutManager;

    private final Font regularFont;

    private final Font boldFont;

    // ==========================================
    // 4. CONSTRUCTOR
    // ==========================================

    public PdfUnicodeTextUtil() {

        this.layoutManager =
                new GlyphLayoutManager(
                        new GlyphLayoutFontManager()
                                .setFontCaching(
                                        GlyphLayoutFontManager
                                                .FontCaching.OFF
                                )
                );

        this.layoutManager.setWriteActualText(true);

        this.layoutManager.setDefaultFontOptions(
                new GlyphLayoutFontManager.FontOptions()
                        .setKerningOn()
                        .setLigaturesOn()
                        .setRunDirectionLtr()
        );

        this.regularFont =
                loadFont(REGULAR_FONT_PATH);

        this.boldFont =
                loadFont(BOLD_FONT_PATH);
    }

    // ==========================================
    // 5. LOAD FONT FROM CLASSPATH
    // ==========================================

    private Font loadFont(String resourcePath) {

        try (InputStream inputStream =
                PdfUnicodeTextUtil.class
                        .getResourceAsStream(resourcePath)) {

            if (inputStream == null) {

                throw new IllegalStateException(
                        "Unicode PDF font not found: "
                                + resourcePath
                );
            }

            String fontName =
                    resourcePath.substring(
                            resourcePath.lastIndexOf('/') + 1
                    );

            Font font =
                    layoutManager.loadFont(
                            fontName,
                            inputStream,
                            12f
                    );

            if (!layoutManager.supportsFont(
                    font.getBaseFont())) {

                throw new IllegalStateException(
                        "Glyph layout not supported: "
                                + resourcePath
                );
            }

            return font;

        } catch (Exception ex) {

            throw new IllegalStateException(
                    "Unable to initialize Unicode PDF font: "
                            + resourcePath,
                    ex
            );
        }
    }

    // ==========================================
    // 6. RESOLVE FONT
    // ==========================================

    private Font resolveFont(boolean bold) {

        return bold ? boldFont : regularFont;
    }

    // ==========================================
    // 7. DETECT DEVANAGARI TEXT
    // ==========================================

    public boolean containsDevanagari(String text) {

        return PdfFontUtil.containsDevanagari(text);
    }

    // ==========================================
    // 8. SANITIZE UNSUPPORTED CHARACTERS
    // ==========================================

    public String sanitizeText(
            String text,
            boolean bold) {

        if (text == null || text.isBlank()) {

            return "";
        }

        Font font = resolveFont(bold);

        String normalizedText =
                text.replace("\r\n", "\n")
                        .replace('\r', '\n')
                        .replace('\t', ' ');

        StringBuilder result =
                new StringBuilder();

        normalizedText.codePoints()
                .forEach(codePoint -> {

                    if (codePoint == '\n') {

                        result.append('\n');

                    } else if (
                            codePoint == 0x200C
                                    || codePoint == 0x200D) {

                        // Preserve Unicode join controls.

                        result.appendCodePoint(codePoint);

                    } else if (
                            codePoint == 0xFE0E
                                    || codePoint == 0xFE0F) {

                        // Ignore presentation selectors.

                    } else if (
                            Character.isISOControl(codePoint)) {

                        // Ignore unsupported control characters.

                    } else if (
                            font.getBaseFont()
                                    .charExists(codePoint)) {

                        result.appendCodePoint(codePoint);

                    } else {

                        result.append('?');
                    }
                });

        return result.toString();
    }

    // ==========================================
    // 9. CALCULATE SHAPED GLYPH METRICS
    // ==========================================

    private TextMetrics calculateMetrics(
            String text,
            Font font,
            float fontSize) {

        if (text == null || text.isEmpty()) {

            return new TextMetrics(
                    0f,
                    0f,
                    0f,
                    0f
            );
        }

        GlyphVector glyphVector =
                layoutManager.computeGlyphVector(
                        font.getBaseFont(),
                        fontSize,
                        text
                );

        Rectangle2D bounds =
                glyphVector.getVisualBounds();

        float advance =
                (float) glyphVector
                        .getGlyphPosition(
                                glyphVector.getNumGlyphs()
                        )
                        .getX();

        float left =
                Math.min(
                        0f,
                        (float) bounds.getMinX()
                );

        float right =
                Math.max(
                        advance,
                        (float) bounds.getMaxX()
                );

        return new TextMetrics(
                left,
                right - left,
                Math.max(
                        0f,
                        (float) -bounds.getMinY()
                ),
                Math.max(
                        0f,
                        (float) bounds.getMaxY()
                )
        );
    }

    // ==========================================
    // 10. PUBLIC TEXT WIDTH CALCULATION
    // ==========================================

    public float calculateTextWidth(
            String text,
            float fontSize,
            boolean bold) {

        validatePositive(
                fontSize,
                "Font size"
        );

        return calculateMetrics(
                sanitizeText(text, bold),
                resolveFont(bold),
                fontSize
        ).width();
    }

    // ==========================================
    // 11. WRAP TEXT INTO LINES
    // ==========================================

    private List<String> wrapText(
            String text,
            Font font,
            float fontSize,
            float maxWidth) {

        List<String> lines =
                new ArrayList<>();

        String[] paragraphs =
                text.split("\n", -1);

        for (String paragraph : paragraphs) {

            if (paragraph.isBlank()) {

                lines.add("");

                continue;
            }

            String[] words =
                    paragraph.trim()
                            .split("\\s+");

            String currentLine = "";

            for (String word : words) {

                String candidate =
                        currentLine.isEmpty()
                                ? word
                                : currentLine + " " + word;

                float width =
                        calculateMetrics(
                                candidate,
                                font,
                                fontSize
                        ).width();

                if (width > maxWidth
                        && !currentLine.isEmpty()) {

                    lines.add(currentLine);

                    currentLine = word;

                } else {

                    currentLine = candidate;
                }
            }

            lines.add(currentLine);
        }

        if (lines.isEmpty()) {

            lines.add("");
        }

        return lines;
    }

    // ==========================================
    // 12. PREPARE TEXT LAYOUT
    // ==========================================

    private TextLayout prepareLayout(
            String text,
            Font font,
            float requestedFontSize,
            float availableWidth) {

        validatePositive(
                requestedFontSize,
                "Font size"
        );

        validatePositive(
                availableWidth,
                "Available width"
        );

        float fontSize = requestedFontSize;

        float minimumFontSize =
                Math.min(
                        requestedFontSize,
                        MIN_FONT_SIZE
                );

        List<String> lines;

        while (true) {

            lines = wrapText(
                    text,
                    font,
                    fontSize,
                    availableWidth
            );

            boolean fits = true;

            for (String line : lines) {

                if (calculateMetrics(
                        line,
                        font,
                        fontSize
                ).width() > availableWidth) {

                    fits = false;

                    break;
                }
            }

            if (fits) {

                break;
            }

            if (fontSize <= minimumFontSize) {

                throw new IllegalArgumentException(
                        "Unicode text cannot fit within "
                                + "the available PDF cell width: "
                                + availableWidth
                );
            }

            fontSize =
                    Math.max(
                            minimumFontSize,
                            fontSize - FONT_SIZE_STEP
                    );
        }

        float ascent = fontSize;

        float descent = fontSize * 0.25f;

        for (String line : lines) {

            TextMetrics metrics =
                    calculateMetrics(
                            line,
                            font,
                            fontSize
                    );

            ascent =
                    Math.max(
                            ascent,
                            metrics.ascent()
                    );

            descent =
                    Math.max(
                            descent,
                            metrics.descent()
                    );
        }

        float lineHeight =
                Math.max(
                        fontSize * LINE_HEIGHT_FACTOR,
                        ascent + descent + 2f
                );

        return new TextLayout(
                List.copyOf(lines),
                fontSize,
                lineHeight,
                ascent,
                descent
        );
    }

    // ==========================================
    // 13. CREATE DEFAULT UNICODE CELL
    // ==========================================

    public PdfPCell createCell(
            String text,
            boolean bold,
            float fontSize,
            float cellWidth,
            Color textColor,
            Color backgroundColor,
            int alignment) {

        return createCell(
                text,
                bold,
                fontSize,
                cellWidth,
                textColor,
                backgroundColor,
                alignment,
                DEFAULT_PADDING
        );
    }

    // ==========================================
    // 14. CREATE CUSTOM UNICODE CELL
    // ==========================================

    public PdfPCell createCell(
            String text,
            boolean bold,
            float fontSize,
            float cellWidth,
            Color textColor,
            Color backgroundColor,
            int alignment,
            float padding) {

        validatePositive(
                cellWidth,
                "Cell width"
        );

        validatePadding(padding);

        validateAlignment(alignment);

        Objects.requireNonNull(
                textColor,
                "Text colour is required"
        );

        Font font = resolveFont(bold);

        String sanitizedText =
                sanitizeText(text, bold);

        float availableWidth =
                cellWidth - padding * 2f;

        TextLayout layout =
                prepareLayout(
                        sanitizedText,
                        font,
                        fontSize,
                        availableWidth
                );

        PdfPCell cell = new PdfPCell();

        cell.setPadding(padding);

        cell.setHorizontalAlignment(alignment);

        cell.setVerticalAlignment(
                Element.ALIGN_MIDDLE
        );

        cell.setMinimumHeight(
                layout.contentHeight()
                        + padding * 2f
        );

        if (backgroundColor != null) {

            cell.setBackgroundColor(
                    backgroundColor
            );
        }

        cell.setCellEvent(
                (pdfCell, position, canvases) ->
                        drawCellText(
                                canvases[PdfPTable.TEXTCANVAS],
                                position,
                                font,
                                layout,
                                textColor,
                                alignment,
                                padding
                        )
        );

        return cell;
    }

    // ==========================================
    // 15. DRAW SHAPED TEXT INSIDE CELL
    // ==========================================

    private void drawCellText(
            PdfContentByte canvas,
            Rectangle position,
            Font font,
            TextLayout layout,
            Color textColor,
            int alignment,
            float padding) {

        float availableWidth =
                position.getWidth() - padding * 2f;

        float availableHeight =
                position.getHeight() - padding * 2f;

        if (availableHeight + 0.1f
                < layout.contentHeight()) {

            throw new IllegalStateException(
                    "Insufficient Unicode PDF cell height"
            );
        }

        float contentTop =
                position.getBottom()
                        + (position.getHeight()
                        + layout.contentHeight()) / 2f;

        float baseline =
                contentTop - layout.ascent();

        canvas.saveState();

        try {

            canvas.beginText();

            try {

                canvas.setFontAndSize(
                        font.getBaseFont(),
                        layout.fontSize()
                );

                canvas.setColorFill(textColor);

                for (String line : layout.lines()) {

                    TextMetrics metrics =
                            calculateMetrics(
                                    line,
                                    font,
                                    layout.fontSize()
                            );

                    if (metrics.width()
                            > availableWidth + 0.1f) {

                        throw new IllegalStateException(
                                "Actual PDF cell width differs "
                                        + "from configured width"
                        );
                    }

                    float x =
                            position.getLeft()
                                    + padding;

                    if (alignment
                            == Element.ALIGN_CENTER) {

                        x = position.getLeft()
                                + (position.getWidth()
                                - metrics.width()) / 2f;

                    } else if (alignment
                            == Element.ALIGN_RIGHT) {

                        x = position.getRight()
                                - padding
                                - metrics.width();
                    }

                    canvas.setTextMatrix(
                            x - metrics.left(),
                            baseline
                    );

                    if (!line.isEmpty()) {

                        layoutManager.showText(
                                canvas,
                                font.getBaseFont(),
                                layout.fontSize(),
                                line
                        );
                    }

                    baseline -= layout.lineHeight();
                }

            } finally {

                canvas.endText();
            }

        } finally {

            canvas.restoreState();
        }
    }

    // ==========================================
    // 16. DRAW SINGLE LINE ON DIRECT CANVAS
    // ==========================================

    public void drawText(
            PdfContentByte canvas,
            String text,
            boolean bold,
            float fontSize,
            float x,
            float y,
            Color textColor) {

        Objects.requireNonNull(
                canvas,
                "PDF canvas is required"
        );

        Objects.requireNonNull(
                textColor,
                "Text colour is required"
        );

        validatePositive(
                fontSize,
                "Font size"
        );

        String sanitizedText =
                sanitizeText(text, bold);

        if (sanitizedText.isEmpty()) {

            return;
        }

        if (sanitizedText.contains("\n")) {

            throw new IllegalArgumentException(
                    "Direct canvas rendering supports "
                            + "single-line text only"
            );
        }

        Font font = resolveFont(bold);

        canvas.saveState();

        try {

            canvas.beginText();

            try {

                canvas.setFontAndSize(
                        font.getBaseFont(),
                        fontSize
                );

                canvas.setColorFill(textColor);

                canvas.setTextMatrix(x, y);

                layoutManager.showText(
                        canvas,
                        font.getBaseFont(),
                        fontSize,
                        sanitizedText
                );

            } finally {

                canvas.endText();
            }

        } finally {

            canvas.restoreState();
        }
    }

    // ==========================================
    // 17. VALIDATE POSITIVE NUMERIC VALUE
    // ==========================================

    private void validatePositive(
            float value,
            String fieldName) {

        if (!Float.isFinite(value)
                || value <= 0f) {

            throw new IllegalArgumentException(
                    fieldName
                            + " must be positive and finite"
            );
        }
    }

    // ==========================================
    // 18. VALIDATE CELL PADDING
    // ==========================================

    private void validatePadding(float padding) {

        if (!Float.isFinite(padding)
                || padding < 0f) {

            throw new IllegalArgumentException(
                    "Cell padding must be non-negative"
            );
        }
    }

    // ==========================================
    // 19. VALIDATE TEXT ALIGNMENT
    // ==========================================

    private void validateAlignment(int alignment) {

        if (alignment != Element.ALIGN_LEFT
                && alignment != Element.ALIGN_CENTER
                && alignment != Element.ALIGN_RIGHT) {

            throw new IllegalArgumentException(
                    "Unsupported Unicode text alignment: "
                            + alignment
            );
        }
    }

    // ==========================================
    // 20. SHAPED TEXT METRICS
    // ==========================================

    private record TextMetrics(
            float left,
            float width,
            float ascent,
            float descent) {
    }

    // ==========================================
    // 21. PREPARED TEXT LAYOUT
    // ==========================================

    private record TextLayout(
            List<String> lines,
            float fontSize,
            float lineHeight,
            float ascent,
            float descent) {

        private float contentHeight() {

            return ascent
                    + descent
                    + Math.max(
                            0,
                            lines.size() - 1
                    ) * lineHeight;
        }
    }
}