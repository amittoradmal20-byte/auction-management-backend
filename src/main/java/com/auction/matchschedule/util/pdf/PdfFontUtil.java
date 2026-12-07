package com.auction.matchschedule.util.pdf;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;

import org.openpdf.text.Font;
import org.openpdf.text.pdf.BaseFont;

public final class PdfFontUtil {

    // ==========================================
    // 1. FONT RESOURCE CONFIGURATION
    // ==========================================

    private static final String REGULAR_FONT_PATH =
            "/fonts/NotoSansDevanagari-Regular.ttf";

    private static final String BOLD_FONT_PATH =
            "/fonts/NotoSansDevanagari-Bold.ttf";

    // ==========================================
    // 2. PRIVATE CONSTRUCTOR
    // ==========================================

    private PdfFontUtil() {
        // Utility class
    }

    // ==========================================
    // 3. LAZY FONT INITIALIZATION
    // ==========================================

    private static final class FontHolder {

        private static final BaseFont REGULAR =
                loadFont(REGULAR_FONT_PATH);

        private static final BaseFont BOLD =
                loadFont(BOLD_FONT_PATH);
    }

    // ==========================================
    // 4. LOAD EMBEDDED UNICODE FONT
    // ==========================================

    private static BaseFont loadFont(
            String resourcePath) {

        try (InputStream inputStream =
                PdfFontUtil.class.getResourceAsStream(
                        resourcePath)) {

            if (inputStream == null) {

                throw new IllegalStateException(
                        "PDF font resource not found: "
                                + resourcePath
                );
            }

            byte[] fontBytes =
                    inputStream.readAllBytes();

            String fontName =
                    resourcePath.substring(
                            resourcePath.lastIndexOf('/') + 1
                    );

            return BaseFont.createFont(
                    fontName,
                    BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED,
                    true,
                    fontBytes,
                    null
            );

        } catch (IOException ex) {

            throw new IllegalStateException(
                    "Unable to read PDF font: "
                            + resourcePath,
                    ex
            );

        } catch (Exception ex) {

            throw new IllegalStateException(
                    "Unable to initialize PDF font: "
                            + resourcePath,
                    ex
            );
        }
    }

    // ==========================================
    // 5. GET REGULAR BASE FONT
    // ==========================================

    public static BaseFont regularBaseFont() {

        return FontHolder.REGULAR;
    }

    // ==========================================
    // 6. GET BOLD BASE FONT
    // ==========================================

    public static BaseFont boldBaseFont() {

        return FontHolder.BOLD;
    }

    // ==========================================
    // 7. CREATE REGULAR UNICODE FONT
    // ==========================================

    public static Font regularFont(
            float size,
            Color color) {

        return new Font(
                regularBaseFont(),
                size,
                Font.NORMAL,
                color
        );
    }

    // ==========================================
    // 8. CREATE BOLD UNICODE FONT
    // ==========================================

    public static Font boldFont(
            float size,
            Color color) {

        return new Font(
                boldBaseFont(),
                size,
                Font.NORMAL,
                color
        );
    }

    // ==========================================
    // 9. DETECT DEVANAGARI TEXT
    // ==========================================

    public static boolean containsDevanagari(
            String text) {

        if (text == null || text.isBlank()) {

            return false;
        }

        return text.codePoints()
                .anyMatch(codePoint ->
                        Character.UnicodeScript.of(codePoint)
                                == Character.UnicodeScript.DEVANAGARI
                );
    }

    // ==========================================
    // 10. VERIFY FONT INITIALIZATION
    // ==========================================

    public static void validateFonts() {

        regularBaseFont();

        boldBaseFont();
    }
}