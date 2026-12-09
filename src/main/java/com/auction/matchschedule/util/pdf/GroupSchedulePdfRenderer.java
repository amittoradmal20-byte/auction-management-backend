package com.auction.matchschedule.util.pdf;

import java.util.Map;
import java.util.Objects;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Image;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import com.auction.matchschedule.dto.response.MatchScheduleResponse;
import com.auction.team.dto.TeamResponse;

public final class GroupSchedulePdfRenderer {

    // ==========================================
    // 1. DOCUMENT-SCOPED DEPENDENCIES
    // ==========================================
    private final PdfImageUtil imageUtil;
    private final PdfUnicodeTextUtil unicode;

    public GroupSchedulePdfRenderer(PdfImageUtil imageUtil) {
        this.imageUtil = Objects.requireNonNull(imageUtil);
        this.unicode = new PdfUnicodeTextUtil();
    }

    // ==========================================
    // 2. GROUP-BASED TOURNAMENT HEADER
    // ==========================================
    public void addHeader(Document document, MatchScheduleResponse schedule,
            TeamResponse selectedTeam, Map<String, Image> imageCache,
            String tournamentName, String teamName, String subtitle,
            String dateText) throws Exception {
        float width = document.right() - document.left();
        PdfPTable table = new PdfPTable(1);
        table.setTotalWidth(width);
        table.setLockedWidth(true);
        table.setSplitRows(false);
        table.setKeepTogether(true);
        table.setSpacingAfter(PdfStyleUtil.MEDIUM_SPACING);

        addLogo(table, schedule.getTournamentLogoUrl(), "CRICKET TOURNAMENT",
                selectedTeam == null ? 90f : 58f, imageCache);
        addTitle(table, tournamentName, width, selectedTeam == null ? 22f : 15f);
        if (selectedTeam != null) {
            addLogo(table, selectedTeam.getLogoUrl(),
                    selectedTeam.getShortName() == null ? "TEAM" : selectedTeam.getShortName(),
                    58f, imageCache);
            addTitle(table, teamName, width, 18f);
        }
        table.addCell(PdfStyleUtil.createGoldAccentCell(1));
        addLabel(table, subtitle, 13f, true);
        addLabel(table, "GROUP BASED LEAGUE", 10f, true);
        addLabel(table, dateText, 10f, false);
        document.add(table);
    }

    // ==========================================
    // 3. SHAPED TITLE WITH KNOWN CELL WIDTH
    // ==========================================
    private void addTitle(PdfPTable table, String title, float width, float size) {
        String clean = title.replace("🏆", "").replace("🏏", "").strip();
        if (clean.isBlank()) {
            clean = "Cricket Tournament";
        }
        PdfPCell cell = unicode.createCell(clean, true, size, width,
                PdfStyleUtil.GOLD_HIGHLIGHT, PdfStyleUtil.PRIMARY_NAVY,
                Element.ALIGN_CENTER, 8f);
        cell.setBorder(Rectangle.NO_BORDER);
        table.addCell(cell);
    }

    // ==========================================
    // 4. LOGO AND FALLBACK
    // ==========================================
    private void addLogo(PdfPTable table, String url, String fallback, float size,
            Map<String, Image> imageCache) {
        PdfPCell cell = PdfStyleUtil.createBorderlessCell(PdfStyleUtil.PRIMARY_NAVY);
        cell.setPadding(6f);
        Image logo = imageUtil.loadImage(url, size, size, imageCache);
        if (logo != null) {
            logo.setAlignment(Element.ALIGN_CENTER);
            cell.addElement(logo);
        } else {
            cell.addElement(PdfStyleUtil.centeredParagraph(fallback,
                    PdfStyleUtil.boldFont(10f, PdfStyleUtil.GOLD_HIGHLIGHT)));
        }
        table.addCell(cell);
    }

    // ==========================================
    // 5. ENGLISH SUBTITLE AND DATE LABELS
    // ==========================================
    private void addLabel(PdfPTable table, String text, float size, boolean bold) {
        PdfPCell cell = PdfStyleUtil.createBorderlessCell(PdfStyleUtil.PRIMARY_NAVY);
        cell.setPadding(4f);
        cell.addElement(PdfStyleUtil.centeredParagraph(text,
                bold ? PdfStyleUtil.boldFont(size, PdfStyleUtil.WHITE)
                     : PdfStyleUtil.regularFont(size, PdfStyleUtil.LIGHT_GOLD)));
        table.addCell(cell);
    }
    // ==========================================
    // 6. GROUP-BASED PARTICIPATING TEAM CARD
    // ==========================================
    public PdfPCell createTeamCard(String name, String shortName, String logoUrl,
            float cardWidth, Map<String, Image> imageCache) {
        // Keep the logo and shaped name in separate nested rows.
        float innerWidth = cardWidth - 6f;
        PdfPTable content = new PdfPTable(1);
        content.setTotalWidth(innerWidth);
        content.setLockedWidth(true);
        content.setSplitRows(false);
        content.setKeepTogether(true);

        PdfPCell logoCell = PdfStyleUtil.createBorderlessCell(PdfStyleUtil.SECONDARY_NAVY);
        logoCell.setPadding(2f);
        logoCell.setMinimumHeight(49f);
        logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Image logo = imageUtil.loadImage(logoUrl, 45f, 45f, imageCache);
        if (logo != null) {
            logo.setAlignment(Element.ALIGN_CENTER);
            logoCell.addElement(logo);
        } else {
            logoCell.addElement(PdfStyleUtil.centeredParagraph(shortName,
                    PdfStyleUtil.boldFont(12f, PdfStyleUtil.LIGHT_GOLD)));
        }
        content.addCell(logoCell);

        PdfPCell nameCell = unicode.createCell(name, true, 9f, innerWidth,
                PdfStyleUtil.WHITE, PdfStyleUtil.SECONDARY_NAVY,
                Element.ALIGN_CENTER, 2f);
        nameCell.setBorder(Rectangle.NO_BORDER);
        content.addCell(nameCell);

        PdfPCell codeCell = unicode.createCell(shortName, false, 8f, innerWidth,
                PdfStyleUtil.LIGHT_GOLD, PdfStyleUtil.SECONDARY_NAVY,
                Element.ALIGN_CENTER, 2f);
        codeCell.setBorder(Rectangle.NO_BORDER);
        content.addCell(codeCell);

        PdfPCell card = PdfStyleUtil.createBrandingCell();
        card.setBackgroundColor(PdfStyleUtil.SECONDARY_NAVY);
        card.setPadding(3f);
        card.setVerticalAlignment(Element.ALIGN_MIDDLE);
        card.addElement(content);
        return card;
    }
    // ==========================================
    // 7. GROUP-BASED FIXTURE PARTICIPANT CELL
    // ==========================================
    public PdfPCell createFixtureTeamCell(String displayName, String shortName,
            String logoUrl, float cellWidth, Map<String, Image> imageCache,
            java.awt.Color background, java.awt.Color textColor, float logoSize) {
        float innerWidth = cellWidth - 8f;
        PdfPTable content = new PdfPTable(1);
        content.setTotalWidth(innerWidth);
        content.setLockedWidth(true);
        content.setSplitRows(false);
        content.setKeepTogether(true);

        Image logo = imageUtil.loadImage(logoUrl, logoSize, logoSize, imageCache);
        if (logo != null) {
            PdfPCell logoCell = PdfStyleUtil.createBorderlessCell(background);
            logoCell.setPadding(2f);
            logo.setAlignment(Element.ALIGN_CENTER);
            logoCell.addElement(logo);
            content.addCell(logoCell);
        }
        PdfPCell nameCell = unicode.createCell(displayName, true, 10f, innerWidth,
                textColor, background, Element.ALIGN_CENTER, 2f);
        nameCell.setBorder(Rectangle.NO_BORDER);
        content.addCell(nameCell);
        if (shortName != null && !shortName.isBlank()
                && !shortName.trim().equals(displayName)) {
            PdfPCell codeCell = unicode.createCell(shortName.trim(), false, 8f,
                    innerWidth, textColor, background, Element.ALIGN_CENTER, 2f);
            codeCell.setBorder(Rectangle.NO_BORDER);
            content.addCell(codeCell);
        }
        PdfPCell cell = PdfStyleUtil.createBaseCell(background);
        cell.setPadding(4f);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.addElement(content);
        return cell;
    }
    // ==========================================
    // 8. GROUP SHOWCASE HEADER
    // ==========================================
    public PdfPCell createGroupShowcaseHeader(String groupName, int teamCount,
            int columns, float width) {
        PdfPCell cell = unicode.createCell(groupName + " - " + teamCount
                + (teamCount == 1 ? " Team" : " Teams"), true, 11f, width,
                PdfStyleUtil.PRIMARY_NAVY, PdfStyleUtil.LIGHT_GOLD,
                Element.ALIGN_CENTER, 4f);
        cell.setColspan(columns);
        return cell;
    }
    // ==========================================
    // 9. GROUP LEAGUE FIXTURE LABEL
    // ==========================================
    public PdfPCell createFixtureGroupCell(String groupName, float width,
            java.awt.Color background) {
        String label = groupName == null || groupName.isBlank()
                ? "-" : groupName.trim();
        // Compact conventional labels; preserve custom group names.
        if (label.matches("(?i)Group\\s+[A-Z0-9]+")) {
            label = label.substring(5).trim();
        }
        return unicode.createCell(label, true, 9f, width,
                PdfStyleUtil.PRIMARY_NAVY, background,
                Element.ALIGN_CENTER, 3f);
    }
    // ==========================================
    // 10. FULL-WIDTH SHAPED SCHEDULE NAME
    // ==========================================
    public PdfPCell createScheduleNameCell(String name, float width) {
        float padding = PdfStyleUtil.PREMIUM_SECTION_PADDING;
        float innerWidth = width - 2f * padding - 2f;
        PdfPTable content = new PdfPTable(1);
        content.setTotalWidth(innerWidth);
        content.setLockedWidth(true);
        content.setHorizontalAlignment(Element.ALIGN_LEFT);
        content.setSplitRows(false);
        PdfPCell label = PdfStyleUtil.createBorderlessCell(PdfStyleUtil.PREMIUM_IVORY);
        label.setPadding(0f);
        label.addElement(new org.openpdf.text.Paragraph("Schedule Name",
                PdfStyleUtil.regularFont(8f, PdfStyleUtil.DARK_GOLD_TEXT)));
        content.addCell(label);
        PdfPCell value = unicode.createCell(name == null || name.isBlank() ? "-" : name,
                true, 12f, innerWidth, PdfStyleUtil.PRIMARY_NAVY,
                PdfStyleUtil.PREMIUM_IVORY, Element.ALIGN_LEFT, 2f);
        value.setBorder(Rectangle.NO_BORDER);
        content.addCell(value);
        PdfPCell cell = PdfStyleUtil.createBaseCell(PdfStyleUtil.PREMIUM_IVORY);
        cell.setBorderColor(PdfStyleUtil.CHAMPAGNE_BORDER);
        cell.setBorderWidthLeft(2f);
        cell.setBorderColorLeft(PdfStyleUtil.PREMIUM_GOLD);
        cell.setPadding(padding);
        cell.addElement(content);
        return cell;
    }
}
