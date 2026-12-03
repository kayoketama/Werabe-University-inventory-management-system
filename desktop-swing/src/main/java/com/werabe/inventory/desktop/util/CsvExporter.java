package com.werabe.inventory.desktop.util;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.awt.Component;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Exports Swing JTable models and report datasets to RFC-4180 CSV files.
 */
public final class CsvExporter {

    private CsvExporter() {}

    public static void exportTable(Component parent, JTable table, String defaultFileName) {
        TableModel model = table.getModel();
        String[] headers = new String[model.getColumnCount()];
        for (int c = 0; c < model.getColumnCount(); c++) {
            headers[c] = model.getColumnName(c);
        }
        List<String[]> rows = new ArrayList<>(table.getRowCount());
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            String[] row = new String[model.getColumnCount()];
            for (int c = 0; c < model.getColumnCount(); c++) {
                Object val = model.getValueAt(modelRow, c);
                row[c] = val == null ? "" : val.toString();
            }
            rows.add(row);
        }
        exportRows(parent, headers, rows, defaultFileName);
    }

    public static void exportRows(Component parent, String[] headers, List<String[]> rows, String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        String normalized = defaultFileName.endsWith(".csv") ? defaultFileName : defaultFileName + ".csv";
        chooser.setSelectedFile(new File(normalized));

        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }

        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write('\uFEFF'); // UTF-8 BOM for Excel compatibility
            writeCsvRow(writer, headers);
            for (String[] row : rows) {
                writeCsvRow(writer, row);
            }
            JOptionPane.showMessageDialog(
                    parent,
                    "Exported " + rows.size() + " record(s) to:\n" + file.getAbsolutePath(),
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    parent,
                    "Unable to save CSV file: " + ex.getMessage(),
                    "Export Failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static void writeCsvRow(BufferedWriter writer, String[] values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) writer.write(',');
            writer.write(escape(values[i]));
        }
        writer.newLine();
    }

    private static String escape(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
