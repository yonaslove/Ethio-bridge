package com.ethiobridge.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates clean, Unicode-capable PDF receipts using Apache PDFBox with bundled NotoSansEthiopic
 * (supporting Amharic/Tigrigna Ge'ez script alongside Latin/Afaan Oromoo text) and dual G.C. / Ethiopian Calendar (E.C.) dates.
 */
@Service
public class ReceiptPdfService {

    private static final String ETHIOPIC_FONT_RESOURCE = "/fonts/NotoSansEthiopic-Regular.ttf";
    private static final String[] EC_MONTHS = {
            "Meskerem", "Tikimt", "Hidar", "Tahsas", "Tir", "Yekatit",
            "Megabit", "Miazia", "Ginbot", "Sene", "Hamle", "Nehase", "Pagume"
    };

    public byte[] buildReceiptPdf(
            String title,
            String reference,
            String dateStr,
            String partyName,
            String partyEmail,
            String paymentMethod,
            String accountLabel,
            String grossAmountEtb,
            String feeAmountEtb,
            String netAmountEtb,
            String status,
            String description) {

        String ecDateLabel = formatDualDate(dateStr);

        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.setVersion(1.4f);
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDFont latinRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDFont latinBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont ethiopicFont = loadEthiopicFont(doc);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.OVERWRITE, false)) {
                // Header banner
                cs.setNonStrokingColor(new Color(13, 148, 136));
                cs.addRect(40, 740, 515, 65);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                drawMixedLine(cs, ethiopicFont, latinBold, 16f, 56, 778, "ETHIOBRIDGE OFFICIAL RECEIPT / የኢትዮብሪጅ ደረሰኝ");
                drawMixedLine(cs, ethiopicFont, latinRegular, 9.5f, 56, 756, "Addis Ababa, Ethiopia  |  Unified Marketplace & Escrow Ledger (ETB)");

                cs.setNonStrokingColor(new Color(15, 23, 42));
                drawMixedLine(cs, ethiopicFont, latinBold, 13f, 50, 705, safeText(title, "Transaction Receipt"));

                float y = 674;
                y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Reference No:", safeText(reference, "-"));
                y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Issued Date (G.C. / E.C.):", ecDateLabel);
                y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Status:", safeText(status, "COMPLETED"));
                y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Account Holder:", safeText(partyName, "Member") + " <" + safeText(partyEmail, "") + ">");
                y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Payment Rail:", safeText(paymentMethod, "CHAPA"));
                if (accountLabel != null && !accountLabel.isBlank()) {
                    y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Destination / Account:", accountLabel.trim());
                }

                // Divider line
                y -= 6;
                cs.setStrokingColor(new Color(203, 213, 225));
                cs.moveTo(50, y);
                cs.lineTo(545, y);
                cs.stroke();
                y -= 26;

                y = drawField(cs, ethiopicFont, latinBold, latinBold, y, "Gross Amount:", safeText(grossAmountEtb, "0.00") + " ETB");
                if (feeAmountEtb != null && !feeAmountEtb.isBlank()) {
                    y = drawField(cs, ethiopicFont, latinBold, latinRegular, y, "Platform Service Fee (10%):", feeAmountEtb.trim() + " ETB");
                }

                // Net highlight box
                cs.setNonStrokingColor(new Color(240, 253, 250));
                cs.addRect(50, y - 10, 495, 30);
                cs.fill();
                cs.setNonStrokingColor(new Color(15, 118, 110));
                drawMixedLine(cs, ethiopicFont, latinBold, 12.5f, 60, y, "Net Amount:   " + safeText(netAmountEtb, "0.00") + " ETB");

                y -= 42;
                cs.setNonStrokingColor(new Color(51, 65, 85));
                drawMixedLine(cs, ethiopicFont, latinRegular, 10f, 50, y, "Notes: " + truncate(safeText(description, ""), 90));

                y -= 34;
                cs.setNonStrokingColor(new Color(100, 116, 139));
                drawMixedLine(cs, ethiopicFont, latinRegular, 9f, 50, y, "Electronically verified by EthioBridge Escrow & Payment Engine.");
            }

            doc.setVersion(1.4f);
            doc.save(out);
            byte[] raw = out.toByteArray();
            int len = raw.length;
            while (len > 0 && (raw[len - 1] == '\n' || raw[len - 1] == '\r')) {
                len--;
            }
            if (len < raw.length) {
                raw = java.util.Arrays.copyOf(raw, len);
            }
            if (raw.length >= 8 && raw[5] == '1' && raw[6] == '.') {
                raw[7] = '4';
            }
            return raw;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to render PDF receipt", e);
        }
    }

    public String toEthiopianCalendarString(LocalDate gregorian) {
        if (gregorian == null) return "";
        long jdn = toJulianDayNumber(gregorian.getYear(), gregorian.getMonthValue(), gregorian.getDayOfMonth());
        // Epoch of Ethiopian calendar is JDN 1724221 (Meskerem 1, Year 1 EC)
        long r = Math.floorMod(jdn - 1723856L, 1461L);
        long n = Math.floorMod(r, 365L) + 365L * (r / 1460L);
        int year = (int) (4L * Math.floorDiv(jdn - 1723856L, 1461L) + Math.floorDiv(r, 365L) - Math.floorDiv(r, 1460L));
        int month = (int) (Math.floorDiv(n, 30L) + 1L);
        int day = (int) (Math.floorMod(n, 30L) + 1L);
        if (month > 13) month = 13;
        return EC_MONTHS[month - 1] + " " + day + ", " + year + " E.C.";
    }

    private long toJulianDayNumber(int year, int month, int day) {
        int a = (14 - month) / 12;
        int y = year + 4800 - a;
        int m = month + 12 * a - 3;
        return day + (153L * m + 2L) / 5L + 365L * y + y / 4L - y / 100L + y / 400L - 32045L;
    }

    private String formatDualDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            LocalDate today = LocalDate.now();
            return today + " (" + toEthiopianCalendarString(today) + ")";
        }
        try {
            LocalDate ld = OffsetDateTime.parse(dateStr).toLocalDate();
            return dateStr + " (" + toEthiopianCalendarString(ld) + ")";
        } catch (Exception ignored) {
            try {
                LocalDate ld = LocalDate.parse(dateStr.substring(0, Math.min(10, dateStr.length())));
                return dateStr + " (" + toEthiopianCalendarString(ld) + ")";
            } catch (Exception ignored2) {
                return dateStr;
            }
        }
    }

    private float drawField(PDPageContentStream cs, PDFont ethiopicFont, PDFont labelFont, PDFont valFont,
                            float y, String label, String value) throws IOException {
        cs.setNonStrokingColor(new Color(71, 85, 105));
        drawMixedLine(cs, ethiopicFont, labelFont, 10.5f, 50, y, label);
        cs.setNonStrokingColor(new Color(15, 23, 42));
        drawMixedLine(cs, ethiopicFont, valFont, 10.5f, 200, y, value);
        return y - 20f;
    }

    private PDFont loadEthiopicFont(PDDocument doc) {
        try (InputStream is = ReceiptPdfService.class.getResourceAsStream(ETHIOPIC_FONT_RESOURCE)) {
            if (is != null) {
                return PDType0Font.load(doc, is, true);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void drawMixedLine(PDPageContentStream cs, PDFont ethiopicFont, PDFont latinFont,
                               float fontSize, float x, float y, String text) throws IOException {
        List<TextSegment> segments = splitScriptSegments(text, ethiopicFont != null);
        float cursorX = x;
        for (TextSegment seg : segments) {
            PDFont font = (seg.ethiopic && ethiopicFont != null) ? ethiopicFont : latinFont;
            String printable = (seg.ethiopic && ethiopicFont != null) ? seg.text : sanitizeLatin(seg.text);
            if (printable.isEmpty()) continue;

            cs.beginText();
            cs.setFont(font, fontSize);
            cs.newLineAtOffset(cursorX, y);
            cs.showText(printable);
            cs.endText();

            cursorX += (font.getStringWidth(printable) / 1000f) * fontSize;
        }
    }

    private record TextSegment(String text, boolean ethiopic) {}

    private List<TextSegment> splitScriptSegments(String text, boolean hasEthiopicFont) {
        List<TextSegment> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;

        StringBuilder current = new StringBuilder();
        boolean currentEthiopic = false;
        boolean started = false;

        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            boolean isEth = hasEthiopicFont && isEthiopicCodePoint(cp);

            if (!started) {
                currentEthiopic = isEth;
                started = true;
            } else if (isEth != currentEthiopic) {
                out.add(new TextSegment(current.toString(), currentEthiopic));
                current.setLength(0);
                currentEthiopic = isEth;
            }
            current.appendCodePoint(cp);
            i += charCount;
        }
        if (current.length() > 0) {
            out.add(new TextSegment(current.toString(), currentEthiopic));
        }
        return out;
    }

    private boolean isEthiopicCodePoint(int cp) {
        return (cp >= 0x1200 && cp <= 0x139F) || (cp >= 0x2D80 && cp <= 0x2DDF) || (cp >= 0xAB00 && cp <= 0xAB2F);
    }

    private String sanitizeLatin(String val) {
        if (val == null) return "";
        StringBuilder sb = new StringBuilder(val.length());
        for (int i = 0; i < val.length(); i++) {
            char c = val.charAt(i);
            sb.append((c >= 0x20 && c <= 0x7E) ? c : '?');
        }
        return sb.toString();
    }

    private String safeText(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private String truncate(String val, int max) {
        if (val == null) return "";
        return val.length() > max ? val.substring(0, max - 3) + "..." : val;
    }
}
