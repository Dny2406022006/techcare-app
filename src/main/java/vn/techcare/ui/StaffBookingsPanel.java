package vn.techcare.ui;

import vn.techcare.booking.Booking;
import vn.techcare.ui.TechCareFacade.StaffBookingView;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class StaffBookingsPanel extends JPanel implements Refreshable {

    private final TechCareFacade facade;
    private final Supplier<String> emailSupplier;
    private final boolean isAdmin;
    private final Consumer<Long> onOrderClaimed;
    private final Runnable onQueueChanged;

    private final IncomingTableModel tableModel = new IncomingTableModel();
    private final JTable table = UiKit.styledTable(tableModel);

    private final JPanel bannerPanel = new JPanel(new BorderLayout());
    private final JLabel bannerLabel = new JLabel("Đang kiểm tra đơn đặt lịch mới...");
    private final JTextArea detailText = UiKit.textArea(12, false);
    private final JPanel rejectForm = new JPanel(new GridBagLayout());
    private final JTextField rejectReasonField = UiKit.textField(22);
    private final JLabel claimedNoticeLabel = new JLabel();
    private final JButton claimBtn;
    private final JButton rejectBtn;
    private int unclaimedCount;

    public StaffBookingsPanel(TechCareFacade facade,
                              Supplier<String> emailSupplier,
                              boolean isAdmin,
                              Consumer<Long> onOrderClaimed,
                              Runnable onQueueChanged) {
        super(new BorderLayout(12, 12));
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.isAdmin = isAdmin;
        this.onOrderClaimed = onOrderClaimed;
        this.onQueueChanged = onQueueChanged;

        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        bannerPanel.setBackground(UiKit.HEADER_BG);
        bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.CYAN, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        bannerLabel.setFont(UiKit.FONT_BOLD);
        bannerLabel.setForeground(UiKit.BLUE);
        bannerPanel.add(bannerLabel, BorderLayout.WEST);
        add(bannerPanel, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel rightCard = UiKit.card("Thông tin đơn đặt lịch");
        rightCard.add(UiKit.scrollArea(detailText), BorderLayout.CENTER);

        JPanel decisionPanel = new JPanel(new BorderLayout(0, 10));
        decisionPanel.setOpaque(false);

        rejectBtn = UiKit.dangerButton("Từ chối đơn", this::handleReject);
        claimBtn = UiKit.successButton("Nhận đơn", this::handleClaim);

        if (isAdmin) {
            rejectForm.setOpaque(false);
            UiKit.addFormRow(rejectForm, 0, "Lý do từ chối *", rejectReasonField);
            decisionPanel.add(rejectForm, BorderLayout.CENTER);
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        claimedNoticeLabel.setFont(UiKit.FONT_BOLD);
        claimedNoticeLabel.setForeground(UiKit.BLUE);
        claimedNoticeLabel.setVisible(false);
        buttons.add(claimedNoticeLabel);
        if (isAdmin) {
            buttons.add(rejectBtn);
        }
        buttons.add(claimBtn);
        decisionPanel.add(buttons, BorderLayout.SOUTH);

        rightCard.add(decisionPanel, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, rightCard);
        split.setResizeWeight(0.58);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                renderSelected();
            }
        });
        renderSelected();
    }

    @Override
    public void refreshData() {
        Long prevId = selected() != null ? selected().booking().getId() : null;
        List<StaffBookingView> feed = facade.incomingBookings();
        unclaimedCount = (int) feed.stream().filter(StaffBookingView::claimable).count();

        if (unclaimedCount == 0) {
            bannerPanel.setBackground(UiKit.SURFACE);
            bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiKit.LINE, 1),
                    BorderFactory.createEmptyBorder(10, 14, 10, 14)
            ));
            bannerLabel.setForeground(UiKit.MUTED);
            bannerLabel.setText("Hiện không có đơn mới chờ nhận (bên dưới là lịch sử các đơn đặt lịch).");
        } else {
            bannerPanel.setBackground(UiKit.HEADER_BG);
            bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiKit.CYAN, 1),
                    BorderFactory.createEmptyBorder(10, 14, 10, 14)
            ));
            bannerLabel.setForeground(UiKit.BLUE);
            bannerLabel.setText("THÔNG BÁO: Có " + unclaimedCount + " đơn đặt lịch mới chưa có kỹ thuật viên nhận.");
        }

        tableModel.setRows(feed);
        if (prevId != null) {
            for (int i = 0; i < feed.size(); i++) {
                if (feed.get(i).booking().getId().equals(prevId)) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        } else if (!feed.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }
        renderSelected();
        if (onQueueChanged != null) {
            onQueueChanged.run();
        }
    }

    public int incomingCount() {
        return unclaimedCount;
    }

    private StaffBookingView selected() {
        int row = table.getSelectedRow();
        return row >= 0 && row < tableModel.getRowCount() ? tableModel.getAt(row) : null;
    }

    private void renderSelected() {
        StaffBookingView v = selected();
        if (v == null) {
            detailText.setText("Chọn một đơn trong danh sách bên trái để xem chi tiết.");
            claimedNoticeLabel.setVisible(false);
            claimBtn.setVisible(false);
            rejectBtn.setVisible(false);
            rejectForm.setVisible(false);
            return;
        }
        Booking b = v.booking();
        String techDisplay = v.technicianName() != null
                ? v.technicianName()
                : (v.claimable() ? TechCareFacade.UNCLAIMED_TECH_LABEL : "Đã hủy");

        detailText.setText("Mã số đơn: #" + b.getId()
                + "\nThiết bị: " + v.deviceLabel()
                + "\nDịch vụ: " + v.serviceName()
                + "\nThời gian hẹn: " + UiKit.formatDateTime(b.getRequestedAtLocal())
                + "\nKỹ thuật viên: " + techDisplay
                + "\n\nMô tả tình trạng máy:\n" + b.getFaultDescription());
        detailText.setCaretPosition(0);

        if (v.claimable()) {
            claimedNoticeLabel.setVisible(false);
            claimBtn.setVisible(true);
            claimBtn.setEnabled(true);
            rejectBtn.setVisible(isAdmin);
            rejectBtn.setEnabled(isAdmin);
            rejectForm.setVisible(isAdmin);
            rejectReasonField.setEditable(isAdmin);
        } else if (v.technicianName() != null) {
            claimBtn.setVisible(false);
            rejectBtn.setVisible(false);
            rejectForm.setVisible(false);
            claimedNoticeLabel.setForeground(UiKit.BLUE);
            claimedNoticeLabel.setText("Đơn này đã được " + v.technicianName() + " nhận");
            claimedNoticeLabel.setVisible(true);
        } else {
            claimBtn.setVisible(false);
            rejectBtn.setVisible(false);
            rejectForm.setVisible(false);
            claimedNoticeLabel.setForeground(UiKit.MUTED);
            claimedNoticeLabel.setText("Đơn này đã bị hủy / từ chối");
            claimedNoticeLabel.setVisible(true);
        }
        revalidate();
        repaint();
    }

    private void handleClaim() {
        StaffBookingView v = selected();
        if (v == null || !v.claimable()) return;
        if (!UiKit.confirm(this, "Bạn muốn nhận đơn #" + v.booking().getId() + " về xử lý?")) return;
        try {
            Long orderId = facade.claimIncomingBooking(v.booking().getId(), emailSupplier.get());
            rejectReasonField.setText("");
            refreshData();
            UiKit.showInfo(this, "Đã nhận đơn thành công. Chuyển sang mục 'Đơn đã nhận' để báo giá và xử lý.");
            if (onOrderClaimed != null) {
                onOrderClaimed.accept(orderId);
            }
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
            refreshData();
        }
    }

    private void handleReject() {
        StaffBookingView v = selected();
        if (v == null || !isAdmin || !v.claimable()) return;
        try {
            String note = rejectReasonField.getText();
            if (note == null || note.isBlank()) {
                UiKit.showError(this, "Vui lòng nhập lý do từ chối yêu cầu.");
                return;
            }
            if (!UiKit.confirm(this, "Từ chối đơn #" + v.booking().getId() + "?")) return;
            facade.rejectIncomingByAdmin(v.booking().getId(), emailSupplier.get(), note);
            rejectReasonField.setText("");
            refreshData();
            UiKit.showInfo(this, "Đã từ chối đơn đặt lịch.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private static class IncomingTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã số đơn", "Thiết bị", "Dịch vụ", "Thời gian hẹn", "Kỹ thuật viên"};
        private List<StaffBookingView> rows = new ArrayList<>();

        void setRows(List<StaffBookingView> data) {
            this.rows = data;
            fireTableDataChanged();
        }

        StaffBookingView getAt(int row) { return rows.get(row); }

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return cols.length; }

        @Override
        public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            StaffBookingView v = rows.get(row);
            return switch (col) {
                case 0 -> "#" + v.booking().getId();
                case 1 -> v.deviceLabel();
                case 2 -> v.serviceName();
                case 3 -> UiKit.formatDateTime(v.booking().getRequestedAtLocal());
                case 4 -> v.technicianName() != null
                        ? v.technicianName()
                        : (v.claimable() ? TechCareFacade.UNCLAIMED_TECH_LABEL : "Đã hủy");
                default -> "";
            };
        }
    }
}
