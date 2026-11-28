package com.werabe.inventory.util;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import javafx.print.PrinterJob;
import javafx.scene.Node;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Exports university inventory reports to professional PDF, CSV, and Printer outputs.
 */
public final class ExportUtil {

    private ExportUtil() {
    }

    public static void exportToPdf(File file, String reportTitle, List<String> headers, List<List<String>> rows, String summaryLine)
            throws Exception {
        Document document = new Document(PageSize.A4.rotate(), 32, 32, 36, 36);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            PdfWriter.getInstance(document, fos);
            document.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(2, 132, 199));
            Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(71, 85, 105));
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(15, 23, 42));

            Paragraph header = new Paragraph("WERABE UNIVERSITY — INVENTORY MANAGEMENT SYSTEM", brandFont);
            header.setAlignment(Element.ALIGN_LEFT);
            document.add(header);

            Paragraph title = new Paragraph(reportTitle, subtitleFont);
            title.setSpacingBefore(4);
            document.add(title);

            Paragraph generated = new Paragraph("Generated: " + DateUtil.formatDateTime(LocalDateTime.now()), metaFont);
            generated.setSpacingAfter(12);
            document.add(generated);

            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);

            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headFont));
                cell.setBackgroundColor(new Color(15, 36, 71));
                cell.setPadding(6);
                cell.setBorderColor(new Color(203, 213, 225));
                table.addCell(cell);
            }

            boolean alternate = false;
            for (List<String> row : rows) {
                Color bg = alternate ? new Color(248, 250, 252) : Color.WHITE;
                alternate = !alternate;
                for (String value : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value, cellFont));
                    cell.setBackgroundColor(bg);
                    cell.setPadding(5);
                    cell.setBorderColor(new Color(226, 232, 240));
                    table.addCell(cell);
                }
            }

            document.add(table);

            if (summaryLine != null && !summaryLine.isBlank()) {
                Paragraph summary = new Paragraph(summaryLine, subtitleFont);
                summary.setSpacingBefore(12);
                document.add(summary);
            }
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    public static void exportToCsv(File file, List<String> headers, List<List<String>> rows) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.println(toCsvLine(headers));
            for (List<String> row : rows) {
                writer.println(toCsvLine(row));
            }
        }
    }

    public static boolean printNode(Node node) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(node.getScene().getWindow())) {
            boolean printed = job.printPage(node);
            if (printed) {
                job.endJob();
                return true;
            }
        }
        return false;
    }

    private static String toCsvLine(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            String val = cells.get(i) == null ? "" : cells.get(i).replace("\"", "\"\"");
            sb.append('"').append(val).append('"');
        }
        return sb.toString();
    }
}
