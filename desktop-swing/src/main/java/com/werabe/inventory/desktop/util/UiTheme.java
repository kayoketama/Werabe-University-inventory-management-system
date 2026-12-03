package com.werabe.inventory.desktop.util;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URL;
import java.util.Locale;

/**
 * Shared visual tokens, component factories, and status cell renderers
 * aligned with Werabe University institutional branding.
 */
public final class UiTheme {

    public static final Color NAVY = new Color(0x02, 0x1D, 0x6B);
    public static final Color NAVY_DARK = new Color(0x01, 0x14, 0x4C);
    public static final Color NAVY_LIGHT = new Color(0x1E, 0x3A, 0x8A);
    public static final Color OCHRE = new Color(0x9E, 0x66, 0x12);
    public static final Color OCHRE_LIGHT = new Color(0xF5, 0x9E, 0x0B);

    public static final Color BG_CANVAS = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_SIDEBAR = new Color(0x0F, 0x17, 0x2A);
    public static final Color BG_SIDEBAR_HOVER = new Color(0x1E, 0x29, 0x3B);
    public static final Color BG_TABLE_ALT = new Color(0xF8, 0xFA, 0xFC);

    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color TEXT_PRIMARY = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_SECONDARY = new Color(0x47, 0x55, 0x69);
    public static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);

    public static final Color SUCCESS = new Color(0x16, 0xA3, 0x4A);
    public static final Color SUCCESS_BG = new Color(0xDC, 0xFC, 0xE7);
    public static final Color WARNING = new Color(0xB4, 0x53, 0x09);
    public static final Color WARNING_BG = new Color(0xFE, 0xF3, 0xC7);
    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);
    public static final Color DANGER_BG = new Color(0xFE, 0xE2, 0xE2);
    public static final Color INFO = new Color(0x1D, 0x4E, 0xD8);
    public static final Color INFO_BG = new Color(0xDB, 0xEA, 0xFE);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.BOLD, 15);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_KPI = new Font("SansSerif", Font.BOLD, 24);

    private UiTheme() {}

    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignoredToo) {
                // Keep default Metal L&F
            }
        }
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.font", FONT_BODY_BOLD);
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("Button.font", FONT_BODY_BOLD);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
    }

    public static ImageIcon loadUniversityLogo(int width, int height) {
        URL url = UiTheme.class.getResource("/images/logo.png");
        if (url == null) {
            return null;
        }
        ImageIcon raw = new ImageIcon(url);
        Image scaled = raw.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        );
    }

    public static Border panelPadding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_CARD);
        panel.setBorder(cardBorder());
        return panel;
    }

    public static JButton primaryButton(String text) {
        return styledButton(text, NAVY, Color.WHITE, NAVY_LIGHT);
    }

    public static JButton accentButton(String text) {
        return styledButton(text, OCHRE, Color.WHITE, new Color(0xB4, 0x76, 0x16));
    }

    public static JButton successButton(String text) {
        return styledButton(text, SUCCESS, Color.WHITE, new Color(0x15, 0x80, 0x3D));
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, DANGER, Color.WHITE, new Color(0xB9, 0x1C, 0x1C));
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY_BOLD);
        btn.setForeground(TEXT_PRIMARY);
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        btn.setOpaque(true);
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) btn.setBackground(BG_TABLE_ALT);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(Color.WHITE);
            }
        });
        return btn;
    }

    private static JButton styledButton(String text, Color bg, Color fg, Color hoverBg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY_BOLD);
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) btn.setBackground(hoverBg);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        styleInput(field);
        return field;
    }

    public static JPasswordField passwordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        styleInput(field);
        return field;
    }

    public static void styleInput(JComponent component) {
        component.setFont(FONT_BODY);
        component.setBackground(Color.WHITE);
        component.setForeground(TEXT_PRIMARY);
        if (component instanceof JTextField || component instanceof JPasswordField) {
            component.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER, 1),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
        }
        component.setPreferredSize(new Dimension(component.getPreferredSize().width, 34));
    }

    public static <T> void styleComboBox(JComboBox<T> combo) {
        combo.setFont(FONT_BODY);
        combo.setBackground(Color.WHITE);
        combo.setForeground(TEXT_PRIMARY);
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 34));
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(32);
        table.setShowGrid(true);
        table.setGridColor(BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xDB, 0xEA, 0xFE));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BODY_BOLD);
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : BG_TABLE_ALT);
                    c.setForeground(TEXT_PRIMARY);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    public static DefaultTableCellRenderer statusBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(FONT_BODY_BOLD);
                if (isSelected) {
                    return label;
                }
                String text = value == null ? "" : value.toString().trim().toLowerCase(Locale.ROOT);
                if (text.contains("out of stock") || text.contains("rejected") || text.contains("damaged")
                        || text.contains("inactive") || text.contains("overdue") || text.contains("lost")) {
                    label.setBackground(DANGER_BG);
                    label.setForeground(DANGER);
                } else if (text.contains("low stock") || text.contains("pending") || text.contains("repair")) {
                    label.setBackground(WARNING_BG);
                    label.setForeground(WARNING);
                } else if (text.contains("available") || text.contains("approved") || text.contains("completed")
                        || text.contains("returned") || text.contains("active") || text.contains("stock_in")) {
                    label.setBackground(SUCCESS_BG);
                    label.setForeground(SUCCESS);
                } else if (text.contains("issued") || text.contains("stock_out")) {
                    label.setBackground(INFO_BG);
                    label.setForeground(INFO);
                } else {
                    label.setBackground(row % 2 == 0 ? Color.WHITE : BG_TABLE_ALT);
                    label.setForeground(TEXT_PRIMARY);
                }
                return label;
            }
        };
    }

    public static JLabel sectionTitle(String title) {
        JLabel label = new JLabel(title);
        label.setFont(FONT_TITLE);
        label.setForeground(NAVY);
        return label;
    }

    public static JLabel subtitleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL);
        label.setForeground(TEXT_MUTED);
        return label;
    }
}
