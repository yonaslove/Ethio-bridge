package com.ethiobridge.service;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates clean, standards-compliant PDF 1.4 ETB payment & escrow receipts without external PDF dependencies.
 */
@Service
public class ReceiptPdfService {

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

        List<String> lines = new ArrayList<>();
        lines.add("BT");
        lines.add("/F2 18 Tf 50 760 Td (ETHIOBRIDGE OFFICIAL RECEIPT) Tj");
        lines.add("/F1 10 Tf 0 -20 Td (Addis Ababa, Ethiopia | Unified Marketplace & Escrow Ledger) Tj");
        lines.add("0 -18 Td (--------------------------------------------------------------------------) Tj");
        lines.add("/F2 13 Tf 0 -24 Td (" + esc(title) + ") Tj");
        lines.add("/F1 11 Tf 0 -24 Td (Reference No:      " + esc(reference) + ") Tj");
        lines.add("0 -18 Td (Issued Date:       " + esc(dateStr) + ") Tj");
        lines.add("0 -18 Td (Status:            " + esc(status) + ") Tj");
        lines.add("0 -18 Td (Account Holder:    " + esc(partyName) + " <" + esc(partyEmail) + ">) Tj");
        lines.add("0 -18 Td (Payment Rail:      " + esc(paymentMethod) + ") Tj");
        if (accountLabel != null && !accountLabel.isBlank()) {
            lines.add("0 -18 Td (Destination/Acct:  " + esc(accountLabel) + ") Tj");
        }
        lines.add("0 -22 Td (--------------------------------------------------------------------------) Tj");
        lines.add("/F2 11 Tf 0 -20 Td (Gross Amount:      " + esc(grossAmountEtb) + " ETB) Tj");
        if (feeAmountEtb != null && !feeAmountEtb.isBlank()) {
            lines.add("/F1 11 Tf 0 -18 Td (Platform Fee:      " + esc(feeAmountEtb) + " ETB) Tj");
        }
        lines.add("/F2 13 Tf 0 -22 Td (Net Amount:        " + esc(netAmountEtb) + " ETB) Tj");
        lines.add("/F1 10 Tf 0 -24 Td (--------------------------------------------------------------------------) Tj");
        lines.add("0 -18 Td (Notes: " + esc(truncate(description, 75)) + ") Tj");
        lines.add("0 -30 Td (Electronically verified by EthioBridge Escrow & Payment Engine.) Tj");
        lines.add("ET");

        String streamContent = String.join("\n", lines) + "\n";
        byte[] streamBytes = streamContent.getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        writeAscii(out, "%PDF-1.4\n");

        offsets.add(out.size()); // obj 1
        writeAscii(out, "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");

        offsets.add(out.size()); // obj 2
        writeAscii(out, "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n");

        offsets.add(out.size()); // obj 3
        writeAscii(out, "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >> endobj\n");

        offsets.add(out.size()); // obj 4
        writeAscii(out, "4 0 obj << /Length " + streamBytes.length + " >> stream\n");
        out.writeBytes(streamBytes);
        writeAscii(out, "endstream endobj\n");

        offsets.add(out.size()); // obj 5
        writeAscii(out, "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n");

        offsets.add(out.size()); // obj 6
        writeAscii(out, "6 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >> endobj\n");

        int xrefPos = out.size();
        writeAscii(out, "xref\n0 7\n0000000000 65535 f \n");
        for (Integer off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer << /Size 7 /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String esc(String val) {
        if (val == null) return "";
        String ascii = val.replaceAll("[^\\x20-\\x7E]", "?");
        return ascii.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private String truncate(String val, int max) {
        if (val == null) return "";
        return val.length() > max ? val.substring(0, max - 3) + "..." : val;
    }
}
