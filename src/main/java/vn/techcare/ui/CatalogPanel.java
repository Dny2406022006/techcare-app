package vn.techcare.ui;

import vn.techcare.catalog.Service;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CatalogPanel extends JPanel implements Refreshable {

    private final TechCareFacade facade;
    private final ServiceTableModel tableModel = new ServiceTableModel();
    private final JTable table = UiKit.styledTable(tableModel);
    private final JTextArea detailArea = UiKit.textArea(6, false);

    public CatalogPanel(TechCareFacade facade, String actionLabel, Consumer<Service> onAction) {
        super(new BorderLayout(12, 12));
        this.facade = facade;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Danh mục dịch vụ sửa chữa & bảo dưỡng");
        title.setFont(UiKit.FONT_H2);
        title.setForeground(UiKit.NAVY);
        top.add(title, BorderLayout.WEST);

        if (actionLabel != null && onAction != null) {
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);
            JButton actionBtn = UiKit.primaryButton(actionLabel, () -> {
                int row = table.getSelectedRow();
                Service selected = row >= 0 ? tableModel.getAt(row) : null;
                onAction.accept(selected);
            });
            actions.add(actionBtn);
            top.add(actions, BorderLayout.EAST);
        }
        add(top, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel detailCard = UiKit.card("Chi tiết dịch vụ đang chọn");
        detailArea.setText("Chọn một dịch vụ trong bảng để xem mô tả chi tiết và giá tham khảo.");
        detailCard.add(UiKit.scrollArea(detailArea), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, detailCard);
        split.setResizeWeight(0.68);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    Service s = tableModel.getAt(row);
                    detailArea.setText("Dịch vụ: " + s.getName()
                            + "\nGiá cơ bản tham khảo: " + UiKit.formatServicePrice(s.getBasePrice())
                            + "\n\nMô tả:\n" + (s.getDescription() != null ? s.getDescription() : "Chưa có mô tả chi tiết."));
                    detailArea.setCaretPosition(0);
                }
            }
        });
    }

    @Override
    public void refreshData() {
        tableModel.setRows(facade.activeServices());
        if (tableModel.getRowCount() > 0 && table.getSelectedRow() < 0) {
            table.setRowSelectionInterval(0, 0);
        }
    }

    private static class ServiceTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã", "Tên dịch vụ", "Giá cơ bản", "Mô tả tóm tắt"};
        private List<Service> rows = new ArrayList<>();

        void setRows(List<Service> data) {
            this.rows = data;
            fireTableDataChanged();
        }

        Service getAt(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return cols.length; }

        @Override
        public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Service s = rows.get(row);
            return switch (col) {
                case 0 -> "#" + s.getId();
                case 1 -> s.getName();
                case 2 -> UiKit.formatServicePrice(s.getBasePrice());
                case 3 -> s.getDescription() == null ? "—" : s.getDescription();
                default -> "";
            };
        }
    }
}
