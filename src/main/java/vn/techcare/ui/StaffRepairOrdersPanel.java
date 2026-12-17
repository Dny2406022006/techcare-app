package vn.techcare.ui;

import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentForm;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.repair.DiagnosisForm;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.HistoryView;
import vn.techcare.ui.TechCareFacade.StaffOrderView;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class StaffRepairOrdersPanel extends JPanel implements Refreshable {

    private final TechCareFacade facade;
    private final Supplier<String> emailSupplier;

    private List<StaffOrderView> allOrders = new ArrayList<>();
    private final OrderTableModel tableModel = new OrderTableModel();
    private final JTable table = UiKit.styledTable(tableModel);
    private final JComboBox<RepairStatus> statusFilter = new JComboBox<>();

    private final JTextArea summaryArea = UiKit.textArea(11, false);

    // Workflow step cards (chỉ hiện sau khi đã nhận đơn)
    private final JPanel diagnosisCard = UiKit.card("1. Báo giá & Phương thức sửa chữa");
    private final JTextArea diagnosisArea = UiKit.textArea(3, true);
    private final JTextArea repairNoteArea = UiKit.textArea(2, true);
    private final JTextField estimatedCostField = UiKit.textField(16);

    private final JPanel startRepairCard = UiKit.card("2. Bắt đầu sửa chữa");
    private final JLabel startHintLabel = new JLabel();
    private final JButton startRepairBtn;

    private final JPanel paymentCard = UiKit.card("3. Chi phí cuối & Thanh toán");
    private final JTextField finalCostField = UiKit.textField(16);
    private final JComboBox<PaymentMethod> paymentMethodCombo = new JComboBox<>(PaymentMethod.values());
    private final JCheckBox paidCheckBox = new JCheckBox("Đã thu đủ tiền (PAID)");
    private final JButton savePaymentBtn;
    private final JButton completeOrderBtn;

    private final JPanel cancelCard = UiKit.card("Hủy phiếu sửa chữa");
    private final JTextField cancelNoteField = UiKit.textField(20);

    public StaffRepairOrdersPanel(TechCareFacade facade, Supplier<String> emailSupplier) {
        super(new BorderLayout(12, 12));
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel heading = new JLabel("Đơn đã nhận của tôi");
        heading.setFont(UiKit.FONT_H2);
        heading.setForeground(UiKit.NAVY);
        top.add(heading, BorderLayout.WEST);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Lọc trạng thái:"));
        statusFilter.addItem(null);
        for (RepairStatus st : RepairStatus.values()) statusFilter.addItem(st);
        UiKit.applyComboRenderer(statusFilter, "Tất cả trạng thái", RepairStatus::label);
        statusFilter.addActionListener(e -> applyFilter());
        filterBar.add(statusFilter);
        top.add(filterBar, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel rightColumn = new JPanel();
        rightColumn.setLayout(new BoxLayout(rightColumn, BoxLayout.Y_AXIS));
        rightColumn.setBackground(UiKit.BG);

        JPanel infoCard = UiKit.card("Chi tiết đơn, phản hồi khách & lịch sử");
        infoCard.add(UiKit.scrollArea(summaryArea), BorderLayout.CENTER);
        addStacked(rightColumn, infoCard);

        // 1. Báo giá & Phương thức sửa chữa
        JPanel diagForm = new JPanel(new GridBagLayout());
        diagForm.setOpaque(false);
        UiKit.addFormRow(diagForm, 0, "Chẩn đoán tình trạng *", UiKit.scrollArea(diagnosisArea));
        UiKit.addFormRow(diagForm, 1, "Mô tả phương thức sửa chữa", UiKit.scrollArea(repairNoteArea));
        UiKit.addFormRow(diagForm, 2, "Chi phí báo giá (VND) *", estimatedCostField);
        diagnosisCard.add(diagForm, BorderLayout.CENTER);
        diagnosisCard.add(rightAligned(UiKit.primaryButton("Lưu & Gửi báo giá", this::handleDiagnosis)), BorderLayout.SOUTH);
        addStacked(rightColumn, diagnosisCard);

        // 2. Bắt đầu sửa chữa
        startRepairCard.add(startHintLabel, BorderLayout.CENTER);
        startRepairBtn = UiKit.successButton("Bắt đầu sửa chữa", () -> {
            StaffOrderView v = selectedView();
            String note = v != null ? "Bắt đầu sửa chữa (KTV: " + v.technicianName() + ")." : "Bắt đầu sửa chữa.";
            handleTransition(RepairStatus.IN_PROGRESS, note);
        });
        startRepairCard.add(rightAligned(startRepairBtn), BorderLayout.SOUTH);
        addStacked(rightColumn, startRepairCard);

        // 3. Chi phí cuối & Thanh toán
        UiKit.applyComboRenderer(paymentMethodCombo, "-- Chọn --", PaymentMethod::label);
        paidCheckBox.setOpaque(false);
        JPanel payForm = new JPanel(new GridBagLayout());
        payForm.setOpaque(false);
        UiKit.addFormRow(payForm, 0, "Chi phí cuối (VND) *", finalCostField);
        UiKit.addFormRow(payForm, 1, "Phương thức", paymentMethodCombo);
        UiKit.addFormRow(payForm, 2, "Trạng thái thu", paidCheckBox);
        paymentCard.add(payForm, BorderLayout.CENTER);

        JPanel payBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        payBtns.setOpaque(false);
        savePaymentBtn = UiKit.primaryButton("Lưu chi phí / Thanh toán", this::handlePayment);
        completeOrderBtn = UiKit.successButton("Hoàn tất phiếu",
                () -> handleTransition(RepairStatus.COMPLETED, "Hoàn tất sửa chữa và bàn giao."));
        payBtns.add(savePaymentBtn);
        payBtns.add(completeOrderBtn);
        paymentCard.add(payBtns, BorderLayout.SOUTH);
        addStacked(rightColumn, paymentCard);

        // 4. Hủy phiếu
        JPanel cancelForm = new JPanel(new GridBagLayout());
        cancelForm.setOpaque(false);
        UiKit.addFormRow(cancelForm, 0, "Lý do hủy *", cancelNoteField);
        cancelCard.add(cancelForm, BorderLayout.CENTER);
        cancelCard.add(rightAligned(UiKit.dangerButton("Hủy phiếu sửa chữa", this::handleCancel)), BorderLayout.SOUTH);
        addStacked(rightColumn, cancelCard);

        JScrollPane rightScroll = new JScrollPane(rightColumn);
        rightScroll.setBorder(null);
        rightScroll.getVerticalScrollBar().setUnitIncrement(16);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, rightScroll);
        split.setResizeWeight(0.50);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                renderSelected();
            }
        });
        renderSelected();
    }

    private static void addStacked(JPanel container, JPanel card) {
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(card);
        container.add(Box.createVerticalStrut(10));
    }

    private static JPanel rightAligned(JButton button) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        p.setOpaque(false);
        p.add(button);
        return p;
    }

    @Override
    public void refreshData() {
        String email = emailSupplier.get();
        if (email == null) return;
        Long selectedId = selectedView() != null ? selectedView().order().getId() : null;

        allOrders = facade.claimedOrders(email);
        applyFilter();

        if (selectedId != null) {
            selectOrderById(selectedId);
        } else if (tableModel.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        }
        renderSelected();
    }

    public void selectOrderById(Long orderId) {
        if (orderId == null) return;
        if (statusFilter.getSelectedItem() != null) {
            statusFilter.setSelectedItem(null);
        }
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (tableModel.getAt(i).order().getId().equals(orderId)) {
                table.setRowSelectionInterval(i, i);
                renderSelected();
                break;
            }
        }
    }

    private void applyFilter() {
        RepairStatus filter = (RepairStatus) statusFilter.getSelectedItem();
        List<StaffOrderView> filtered = filter == null
                ? allOrders
                : allOrders.stream().filter(v -> v.order().getStatus() == filter).toList();
        tableModel.setRows(filtered);
        if (!filtered.isEmpty() && table.getSelectedRow() < 0) {
            table.setRowSelectionInterval(0, 0);
        }
        renderSelected();
    }

    private StaffOrderView selectedView() {
        int row = table.getSelectedRow();
        return row >= 0 && row < tableModel.getRowCount() ? tableModel.getAt(row) : null;
    }

    private void renderSelected() {
        StaffOrderView v = selectedView();
        if (v == null) {
            summaryArea.setText("Bạn chưa nhận đơn nào (hoặc chọn một đơn đã nhận bên trái để báo giá, xem phản hồi khách và cập nhật tiến độ).");
            diagnosisCard.setVisible(false);
            startRepairCard.setVisible(false);
            paymentCard.setVisible(false);
            cancelCard.setVisible(false);
            return;
        }

        RepairOrder o = v.order();
        Payment p = v.payment();

        StringBuilder sb = new StringBuilder();
        sb.append("=== PHIẾU SỬA CHỮA #").append(o.getId()).append(" ===\n");
        sb.append("Trạng thái sửa chữa: ").append(o.getStatus().label()).append("\n");
        sb.append("Khách hàng: ").append(v.customerLabel()).append("\n");
        sb.append("Thiết bị: ").append(v.deviceLabel()).append("\n");
        sb.append("Dịch vụ: ").append(v.serviceName()).append("\n");
        sb.append("Người nhận xử lý: ").append(v.technicianName()).append("\n");
        if (v.booking() != null) {
            sb.append("Mô tả lỗi của khách: ").append(v.booking().getFaultDescription()).append("\n");
        }
        sb.append("Chẩn đoán: ").append(o.getDiagnosis() != null ? o.getDiagnosis() : "Chưa nhập").append("\n");
        if (o.getRepairNote() != null) sb.append("Phương thức sửa chữa: ").append(o.getRepairNote()).append("\n");
        sb.append("Báo giá dự kiến: ").append(UiKit.formatMoney(o.getEstimatedCost())).append("\n");
        sb.append("Phản hồi của khách: ").append(o.getQuoteStatus() != null ? o.getQuoteStatus().label() : "Chưa gửi báo giá").append("\n");
        sb.append("Chi phí cuối: ").append(UiKit.formatMoney(o.getFinalCost())).append("\n");
        sb.append("Thanh toán: ").append(p == null ? "Chưa ghi nhận" : (p.getStatus().label() + " · " + p.getMethod().label())).append("\n");

        sb.append("\n--- Lịch sử phiếu ---\n");
        for (HistoryView hv : v.history()) {
            String tr = hv.entry().getOldStatus() == null
                    ? "Tạo phiếu -> " + hv.entry().getNewStatus().label()
                    : hv.entry().getOldStatus().label() + " -> " + hv.entry().getNewStatus().label();
            sb.append("• ").append(UiKit.formatDateTime(hv.entry().getCreatedAtLocal()))
                    .append(" | ").append(tr).append(" (").append(hv.actorName()).append(")");
            if (hv.entry().getNote() != null && !hv.entry().getNote().isBlank()) {
                sb.append(": ").append(hv.entry().getNote());
            }
            sb.append("\n");
        }
        summaryArea.setText(sb.toString());
        summaryArea.setCaretPosition(0);

        boolean activeOrder = o.getStatus() == RepairStatus.CONFIRMED || o.getStatus() == RepairStatus.IN_PROGRESS;

        boolean canDiagnose = o.getStatus() == RepairStatus.CONFIRMED
                && (o.getQuoteStatus() == null || o.getQuoteStatus() == QuoteStatus.REJECTED);
        diagnosisCard.setVisible(canDiagnose);
        if (canDiagnose) {
            diagnosisArea.setText(o.getDiagnosis() != null ? o.getDiagnosis() : "");
            repairNoteArea.setText(o.getRepairNote() != null ? o.getRepairNote() : "");
            estimatedCostField.setText(o.getEstimatedCost() != null ? o.getEstimatedCost().toPlainString() : "");
        }

        boolean quoteApproved = o.getStatus() == RepairStatus.CONFIRMED && o.getQuoteStatus() == QuoteStatus.APPROVED;
        startRepairCard.setVisible(quoteApproved);
        if (quoteApproved) {
            startRepairBtn.setEnabled(true);
            startHintLabel.setText("Khách đã đồng ý báo giá. Có thể bấm bắt đầu sửa chữa.");
        }

        boolean inProgress = o.getStatus() == RepairStatus.IN_PROGRESS;
        paymentCard.setVisible(inProgress);
        if (inProgress) {
            finalCostField.setText(o.getFinalCost() != null
                    ? o.getFinalCost().toPlainString()
                    : (o.getEstimatedCost() != null ? o.getEstimatedCost().toPlainString() : ""));
            paymentMethodCombo.setSelectedItem(p != null ? p.getMethod() : PaymentMethod.CASH);
            boolean alreadyPaid = p != null && p.getStatus() == PaymentStatus.PAID;
            paidCheckBox.setSelected(alreadyPaid);
            finalCostField.setEditable(!alreadyPaid);
            paymentMethodCombo.setEnabled(!alreadyPaid);
            paidCheckBox.setEnabled(!alreadyPaid);
            savePaymentBtn.setEnabled(!alreadyPaid);
            completeOrderBtn.setEnabled(alreadyPaid && o.getFinalCost() != null);
        }

        cancelCard.setVisible(activeOrder);
        revalidate();
        repaint();
    }

    private void handleDiagnosis() {
        StaffOrderView v = selectedView();
        if (v == null) return;
        try {
            DiagnosisForm form = new DiagnosisForm();
            form.setDiagnosis(diagnosisArea.getText());
            form.setRepairNote(repairNoteArea.getText());
            form.setEstimatedCost(UiKit.parseMoney(estimatedCostField.getText(), "chi phí báo giá"));
            facade.saveDiagnosisAndQuote(v.order().getId(), emailSupplier.get(), form);
            refreshData();
            UiKit.showInfo(this, "Đã lưu phương thức sửa chữa và gửi báo giá cho khách hàng.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handlePayment() {
        StaffOrderView v = selectedView();
        if (v == null) return;
        try {
            PaymentForm form = new PaymentForm();
            form.setFinalCost(UiKit.parseMoney(finalCostField.getText(), "chi phí cuối cùng"));
            form.setMethod((PaymentMethod) paymentMethodCombo.getSelectedItem());
            form.setPaid(paidCheckBox.isSelected());
            facade.recordPayment(v.order().getId(), emailSupplier.get(), form);
            refreshData();
            UiKit.showInfo(this, "Đã lưu thông tin chi phí và thanh toán.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handleTransition(RepairStatus target, String defaultNote) {
        StaffOrderView v = selectedView();
        if (v == null) return;
        if (!UiKit.confirm(this, "Chuyển phiếu #" + v.order().getId() + " sang trạng thái '" + target.label() + "'?")) return;
        try {
            facade.transitionOrder(v.order().getId(), emailSupplier.get(), target, defaultNote);
            refreshData();
            UiKit.showInfo(this, "Đã cập nhật trạng thái phiếu sang " + target.label() + ".");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handleCancel() {
        StaffOrderView v = selectedView();
        if (v == null) return;
        String note = cancelNoteField.getText();
        if (note == null || note.isBlank()) {
            UiKit.showError(this, "Vui lòng nhập lý do hủy phiếu.");
            return;
        }
        if (!UiKit.confirm(this, "Bạn có chắc muốn HỦY phiếu sửa chữa #" + v.order().getId() + "?")) return;
        try {
            facade.transitionOrder(v.order().getId(), emailSupplier.get(), RepairStatus.CANCELLED, note);
            cancelNoteField.setText("");
            refreshData();
            UiKit.showInfo(this, "Đã hủy phiếu sửa chữa.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private static class OrderTableModel extends AbstractTableModel {
        private final String[] cols = {"Phiếu", "Khách hàng", "Thiết bị", "Trạng thái sửa", "Phản hồi khách", "Chi phí cuối"};
        private List<StaffOrderView> rows = new ArrayList<>();

        void setRows(List<StaffOrderView> data) {
            this.rows = data;
            fireTableDataChanged();
        }

        StaffOrderView getAt(int row) { return rows.get(row); }

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return cols.length; }

        @Override
        public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            StaffOrderView v = rows.get(row);
            RepairOrder o = v.order();
            return switch (col) {
                case 0 -> "#" + o.getId();
                case 1 -> v.customerLabel();
                case 2 -> v.deviceLabel();
                case 3 -> o.getStatus().label();
                case 4 -> o.getQuoteStatus() != null ? o.getQuoteStatus().label() : "Chưa báo giá";
                case 5 -> o.getFinalCost() != null ? UiKit.formatMoney(o.getFinalCost()) : "—";
                default -> "";
            };
        }
    }
}
