package vn.techcare.ui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class UiKit {

    public static final Color NAVY = new Color(0x10, 0x2A, 0x43);
    public static final Color BLUE = new Color(0x12, 0x3F, 0x67);
    public static final Color CYAN = new Color(0x07, 0x89, 0xA8);
    public static final Color BG = new Color(0xF5, 0xF9, 0xFC);
    public static final Color SURFACE = Color.WHITE;
    public static final Color HEADER_BG = new Color(0xEE, 0xF8, 0xFB);
    public static final Color LINE = new Color(0xD9, 0xE5, 0xEE);
    public static final Color MUTED = new Color(0x62, 0x7D, 0x98);
    public static final Color DANGER = new Color(0xB9, 0x1C, 0x1C);
    public static final Color SUCCESS = new Color(0x15, 0x80, 0x3D);

    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_H2 = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_H1 = new Font("Segoe UI", Font.BOLD, 22);

    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DecimalFormat VND_FMT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("vi", "VN"));
        symbols.setGroupingSeparator('.');
        VND_FMT = new DecimalFormat("#,##0", symbols);
    }

    private UiKit() {}

    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("Button.font", FONT_BOLD);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("PasswordField.font", FONT_BODY);
        UIManager.put("TextArea.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.font", FONT_BOLD);
        UIManager.put("TabbedPane.font", FONT_BOLD);
        UIManager.put("CheckBox.font", FONT_BODY);
    }

    public static JButton primaryButton(String text, Runnable action) {
        return button(text, BLUE, Color.WHITE, BLUE, action);
    }

    public static JButton secondaryButton(String text, Runnable action) {
        return button(text, SURFACE, BLUE, LINE, action);
    }

    public static JButton dangerButton(String text, Runnable action) {
        return button(text, DANGER, Color.WHITE, DANGER, action);
    }

    public static JButton successButton(String text, Runnable action) {
        return button(text, SUCCESS, Color.WHITE, SUCCESS, action);
    }

    private static JButton button(String text, Color bg, Color fg, Color borderColor, Runnable action) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setFont(FONT_BOLD);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 1),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        if (action != null) {
            btn.addActionListener(e -> action.run());
        }
        return btn;
    }

    public static JPanel card(String title) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(SURFACE);
        Border outer = BorderFactory.createLineBorder(LINE, 1);
        Border inner = BorderFactory.createEmptyBorder(14, 16, 14, 16);
        panel.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        if (title != null && !title.isBlank()) {
            JLabel lbl = new JLabel(title);
            lbl.setFont(FONT_H2);
            lbl.setForeground(NAVY);
            panel.add(lbl, BorderLayout.NORTH);
        }
        return panel;
    }

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        return field;
    }

    public static JPasswordField passwordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        return field;
    }

    public static JTextArea textArea(int rows, boolean editable) {
        JTextArea area = new JTextArea(rows, 24);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(editable);
        area.setBackground(editable ? SURFACE : BG);
        area.setForeground(NAVY);
        area.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        return area;
    }

    public static JScrollPane scrollArea(JTextArea area) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(LINE, 1));
        return scroll;
    }

    public static JTable styledTable(TableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(30);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setGridColor(LINE);
        table.setSelectionBackground(new Color(0xD6, 0xF1, 0xF8));
        table.setSelectionForeground(NAVY);
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setBackground(HEADER_BG);
        headerRenderer.setForeground(BLUE);
        headerRenderer.setFont(FONT_BOLD);
        headerRenderer.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        return table;
    }

    public static <T> void applyComboRenderer(JComboBox<T> combo, String emptyText, Function<T, String> formatter) {
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == null) {
                    setText(emptyText);
                } else {
                    @SuppressWarnings("unchecked")
                    T item = (T) value;
                    setText(formatter.apply(item));
                }
                return this;
            }
        });
    }

    public static void addFormRow(JPanel form, int row, String labelText, JComponent input) {
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = row;
        left.anchor = GridBagConstraints.NORTHWEST;
        left.insets = new Insets(6, 0, 6, 12);
        JLabel label = new JLabel(labelText);
        label.setFont(FONT_BOLD);
        label.setForeground(NAVY);
        form.add(label, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = row;
        right.weightx = 1.0;
        right.fill = GridBagConstraints.HORIZONTAL;
        right.insets = new Insets(4, 0, 4, 0);
        form.add(input, right);
    }

    public static String formatMoney(BigDecimal amount) {
        return amount == null ? "Chưa cập nhật" : VND_FMT.format(amount) + " ₫";
    }

    // shortcut: base_price = 0 represents "Liên hệ" to fit NOT NULL CHECK(base_price >= 0)
    public static String formatServicePrice(BigDecimal amount) {
        return amount == null || amount.signum() == 0 ? "Liên hệ" : formatMoney(amount);
    }

    public static BigDecimal parseServicePrice(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập giá dịch vụ hoặc chữ 'Liên hệ'.");
        }
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.equals("liên hệ") || trimmed.equals("lien he")) {
            return BigDecimal.ZERO;
        }
        return parseMoney(raw, "giá cơ bản");
    }

    public static BigDecimal parseOptionalMoney(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return parseMoney(raw, fieldLabel);
    }

    public static BigDecimal parseMoney(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập " + fieldLabel + ".");
        }
        String normalized = raw.trim().replace(".", "").replace(",", "").replace("₫", "").trim();
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldLabel + " phải là số nguyên VND hợp lệ.");
        }
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "—" : DATE_TIME_FMT.format(dt);
    }

    public static void appendHistory(StringBuilder sb, List<TechCareFacade.HistoryView> history) {
        sb.append("\n--- Lịch sử xử lý ---\n");
        for (TechCareFacade.HistoryView hv : history) {
            String tr = hv.entry().getOldStatus() == null
                    ? "Tạo phiếu -> " + hv.entry().getNewStatus().label()
                    : hv.entry().getOldStatus().label() + " -> " + hv.entry().getNewStatus().label();
            sb.append("• ").append(formatDateTime(hv.entry().getCreatedAtLocal()))
                    .append(" | ").append(tr).append(" (").append(hv.actorName()).append(")");
            if (hv.entry().getNote() != null && !hv.entry().getNote().isBlank()) {
                sb.append(": ").append(hv.entry().getNote());
            }
            sb.append("\n");
        }
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Lỗi dữ liệu / Nghiệp vụ", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Xác nhận thao tác",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
