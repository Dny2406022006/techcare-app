package vn.techcare.ui;

import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingStatus;
import vn.techcare.catalog.Service;
import vn.techcare.device.Device;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.repair.AdminOrderForm;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.AdminOrderView;
import vn.techcare.ui.TechCareFacade.HistoryView;
import vn.techcare.user.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class AdminOrdersPanel extends JPanel implements Refreshable {

    private static final String FILTER_ALL = "Tất cả đơn";
    private static final String FILTER_PENDING = "Chờ duyệt (PENDING)";

    private final TechCareFacade facade;
    private final Supplier<String> emailSupplier;
    private final Runnable onDataChanged;

    private List<AdminOrderView> allOrders = new ArrayList<>();
    private final AdminOrderTableModel tableModel = new AdminOrderTableModel();
    private final JTable table = UiKit.styledTable(tableModel);
    private final JComboBox<Object> filterCombo = new JComboBox<>();

    private final JTextArea detailText = UiKit.textArea(18, false);
    private final JButton editBtn;
    private final JButton deleteBtn;

    public AdminOrdersPanel(TechCareFacade facade, Supplier<String> emailSupplier, Runnable onDataChanged) {
        super(new BorderLayout(12, 12));
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.onDataChanged = onDataChanged;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Quản lý tất cả Phiếu sửa chữa & Đơn đặt lịch (Chỉ Admin)");
        title.setFont(UiKit.FONT_H2);
        title.setForeground(UiKit.NAVY);
        top.add(title, BorderLayout.WEST);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Lọc trạng thái:"));
        filterCombo.addItem(FILTER_ALL);
        filterCombo.addItem(FILTER_PENDING);
        for (RepairStatus st : RepairStatus.values()) {
            filterCombo.addItem(st);
        }
        UiKit.applyComboRenderer(filterCombo, FILTER_ALL, item -> {
            if (item instanceof RepairStatus rs) return "Phiếu: " + rs.label();
            return item.toString();
        });
        filterCombo.addActionListener(e -> applyFilter());
        filterBar.add(filterCombo);
        top.add(filterBar, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel detailCard = UiKit.card("Chi tiết đơn (Quyền Admin)");
        detailCard.add(UiKit.scrollArea(detailText), BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        deleteBtn = UiKit.dangerButton("Xoá đơn", this::handleDelete);
        editBtn = UiKit.primaryButton("Chỉnh sửa thông tin", this::openEditDialog);
        btns.add(deleteBtn);
        btns.add(editBtn);
        detailCard.add(btns, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detailCard);
        split.setResizeWeight(0.56);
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
        String email = emailSupplier.get();
        if (email == null) return;
        Long selectedId = selectedView() != null ? selectedView().booking().getId() : null;
        allOrders = facade.adminAllOrders(email);
        applyFilter();
        if (selectedId != null) {
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                if (tableModel.getAt(i).booking().getId().equals(selectedId)) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        } else if (tableModel.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        }
        renderSelected();
    }

    private void applyFilter() {
        Object selected = filterCombo.getSelectedItem();
        List<AdminOrderView> filtered;
        if (selected == null || FILTER_ALL.equals(selected)) {
            filtered = allOrders;
        } else if (FILTER_PENDING.equals(selected)) {
            filtered = allOrders.stream()
                    .filter(v -> v.booking().getStatus() == BookingStatus.PENDING)
                    .toList();
        } else if (selected instanceof RepairStatus rs) {
            filtered = allOrders.stream()
                    .filter(v -> v.order() != null && v.order().getStatus() == rs)
                    .toList();
        } else {
            filtered = allOrders;
        }
        tableModel.setRows(filtered);
        if (!filtered.isEmpty() && table.getSelectedRow() < 0) {
            table.setRowSelectionInterval(0, 0);
        }
        renderSelected();
    }

    private AdminOrderView selectedView() {
        int row = table.getSelectedRow();
        return row >= 0 && row < tableModel.getRowCount() ? tableModel.getAt(row) : null;
    }

    private void renderSelected() {
        AdminOrderView v = selectedView();
        if (v == null) {
            detailText.setText("Chọn một đơn bên trái để xem chi tiết, chỉnh sửa hoặc xoá toàn bộ đơn.");
            editBtn.setEnabled(false);
            deleteBtn.setEnabled(false);
            return;
        }
        editBtn.setEnabled(true);
        deleteBtn.setEnabled(true);

        Booking b = v.booking();
        Device d = v.device();
        User c = v.customer();
        RepairOrder o = v.order();
        Payment p = v.payment();

        StringBuilder sb = new StringBuilder();
        sb.append("=== ĐƠN #").append(b.getId()).append(" ===\n");
        sb.append("Khách hàng: ").append(c != null ? (c.getFullName() + " (" + c.getEmail() + ")") : ("Khách #" + b.getCustomerId())).append("\n");
        sb.append("Thiết bị: ").append(d != null ? d.getDeviceName() : ("#" + b.getDeviceId()));
        if (d != null && d.getModel() != null) sb.append(" - ").append(d.getModel());
        if (d != null && d.getSerialNumber() != null) sb.append(" [SN: ").append(d.getSerialNumber()).append("]");
        sb.append("\n");
        sb.append("Dịch vụ: ").append(v.serviceName()).append("\n");
        sb.append("Giờ hẹn: ").append(UiKit.formatDateTime(b.getRequestedAtLocal())).append("\n");
        sb.append("Trạng thái đặt lịch: ").append(b.getStatus().label()).append("\n");
        sb.append("Mô tả lỗi: ").append(b.getFaultDescription()).append("\n");
        if (b.getDecisionNote() != null) sb.append("Ghi chú phản hồi: ").append(b.getDecisionNote()).append("\n");

        if (o != null) {
            sb.append("\n=== PHIẾU SỬA CHỮA #").append(o.getId()).append(" ===\n");
            sb.append("Kỹ thuật viên: ").append(v.technicianName()).append("\n");
            sb.append("Trạng thái sửa: ").append(o.getStatus().label()).append("\n");
            sb.append("Chẩn đoán: ").append(o.getDiagnosis() != null ? o.getDiagnosis() : "—").append("\n");
            sb.append("Phương thức sửa chữa: ").append(o.getRepairNote() != null ? o.getRepairNote() : "—").append("\n");
            sb.append("Chi phí dự kiến: ").append(UiKit.formatMoney(o.getEstimatedCost())).append("\n");
            sb.append("Báo giá: ").append(o.getQuoteStatus() != null ? o.getQuoteStatus().label() : "Chưa gửi").append("\n");
            sb.append("Chi phí cuối: ").append(UiKit.formatMoney(o.getFinalCost())).append("\n");
            sb.append("Thanh toán: ").append(p != null ? (p.getStatus().label() + " · " + p.getMethod().label()) : "Chưa có").append("\n");

            sb.append("\n--- Lịch sử xử lý ---\n");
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
        }
        detailText.setText(sb.toString());
        detailText.setCaretPosition(0);
    }

    private void openEditDialog() {
        AdminOrderView v = selectedView();
        if (v == null) return;

        List<Service> allServices = facade.allServices();
        List<User> staffList = facade.assignableStaff();
        Booking b = v.booking();
        Device d = v.device();
        RepairOrder o = v.order();
        Payment p = v.payment();

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Admin chỉnh sửa toàn bộ thông tin đơn #" + b.getId(), true);
        JPanel content = UiKit.card(null);

        JTextField deviceNameField = UiKit.textField(24);
        JTextField modelField = UiKit.textField(24);
        JTextField serialField = UiKit.textField(24);
        if (d != null) {
            deviceNameField.setText(d.getDeviceName());
            modelField.setText(d.getModel() != null ? d.getModel() : "");
            serialField.setText(d.getSerialNumber() != null ? d.getSerialNumber() : "");
        }

        ServiceSelectPanel serviceSelect = new ServiceSelectPanel(allServices);
        serviceSelect.setSelectedServiceIds(b.getServiceIds());

        DateTimeInputPanel dateTimeInput = new DateTimeInputPanel();
        dateTimeInput.setDateTime(b.getRequestedAtLocal());
        JTextArea faultArea = UiKit.textArea(3, true);
        faultArea.setText(b.getFaultDescription());

        JComboBox<BookingStatus> bookingStatusCombo = new JComboBox<>(BookingStatus.values());
        UiKit.applyComboRenderer(bookingStatusCombo, "-- Chọn --", BookingStatus::label);
        bookingStatusCombo.setSelectedItem(b.getStatus());

        JTextField decisionNoteField = UiKit.textField(24);
        decisionNoteField.setText(b.getDecisionNote() != null ? b.getDecisionNote() : "");

        JComboBox<User> techCombo = new JComboBox<>();
        techCombo.addItem(null);
        for (User u : staffList) techCombo.addItem(u);
        UiKit.applyComboRenderer(techCombo, TechCareFacade.UNCLAIMED_TECH_LABEL, u -> u.getFullName() + " (" + u.getRole().label() + ")");
        if (o != null && o.getTechnicianId() != null) {
            for (int i = 1; i < techCombo.getItemCount(); i++) {
                if (techCombo.getItemAt(i).getId().equals(o.getTechnicianId())) {
                    techCombo.setSelectedIndex(i);
                    break;
                }
            }
        }

        JComboBox<RepairStatus> orderStatusCombo = new JComboBox<>(RepairStatus.values());
        UiKit.applyComboRenderer(orderStatusCombo, "-- Chọn --", RepairStatus::label);
        if (o != null) orderStatusCombo.setSelectedItem(o.getStatus());

        JTextArea diagnosisArea = UiKit.textArea(3, true);
        JTextArea repairNoteArea = UiKit.textArea(2, true);
        JTextField estimatedCostField = UiKit.textField(24);
        JComboBox<QuoteStatus> quoteStatusCombo = new JComboBox<>();
        quoteStatusCombo.addItem(null);
        for (QuoteStatus qs : QuoteStatus.values()) quoteStatusCombo.addItem(qs);
        UiKit.applyComboRenderer(quoteStatusCombo, "Chưa gửi báo giá", QuoteStatus::label);

        JTextField finalCostField = UiKit.textField(24);
        JComboBox<PaymentStatus> paymentStatusCombo = new JComboBox<>();
        paymentStatusCombo.addItem(null);
        for (PaymentStatus ps : PaymentStatus.values()) paymentStatusCombo.addItem(ps);
        UiKit.applyComboRenderer(paymentStatusCombo, "Chưa ghi nhận thanh toán", PaymentStatus::label);

        JComboBox<PaymentMethod> paymentMethodCombo = new JComboBox<>(PaymentMethod.values());
        UiKit.applyComboRenderer(paymentMethodCombo, "-- Chọn --", PaymentMethod::label);

        if (o != null) {
            diagnosisArea.setText(o.getDiagnosis() != null ? o.getDiagnosis() : "");
            repairNoteArea.setText(o.getRepairNote() != null ? o.getRepairNote() : "");
            estimatedCostField.setText(o.getEstimatedCost() != null ? o.getEstimatedCost().toPlainString() : "");
            quoteStatusCombo.setSelectedItem(o.getQuoteStatus());
            finalCostField.setText(o.getFinalCost() != null ? o.getFinalCost().toPlainString() : "");
        }
        if (p != null) {
            paymentStatusCombo.setSelectedItem(p.getStatus());
            paymentMethodCombo.setSelectedItem(p.getMethod());
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        int row = 0;
        UiKit.addFormRow(form, row++, "Tên máy / Thiết bị *", deviceNameField);
        UiKit.addFormRow(form, row++, "Model", modelField);
        UiKit.addFormRow(form, row++, "Số Serial (S/N)", serialField);
        UiKit.addFormRow(form, row++, "Dịch vụ *", serviceSelect);
        UiKit.addFormRow(form, row++, "Thời gian hẹn *", dateTimeInput);
        UiKit.addFormRow(form, row++, "Mô tả tình trạng *", UiKit.scrollArea(faultArea));
        UiKit.addFormRow(form, row++, "Trạng thái đặt lịch *", bookingStatusCombo);
        UiKit.addFormRow(form, row++, "Ghi chú phản hồi booking", decisionNoteField);
        UiKit.addFormRow(form, row++, "Kỹ thuật viên nhận đơn", techCombo);
        UiKit.addFormRow(form, row++, "Trạng thái phiếu sửa", orderStatusCombo);
        UiKit.addFormRow(form, row++, "Chẩn đoán kỹ thuật", UiKit.scrollArea(diagnosisArea));
        UiKit.addFormRow(form, row++, "Mô tả phương thức sửa chữa", UiKit.scrollArea(repairNoteArea));
        UiKit.addFormRow(form, row++, "Chi phí dự kiến (VND)", estimatedCostField);
        UiKit.addFormRow(form, row++, "Trạng thái báo giá", quoteStatusCombo);
        UiKit.addFormRow(form, row++, "Chi phí cuối cùng (VND)", finalCostField);
        UiKit.addFormRow(form, row++, "Trạng thái thanh toán", paymentStatusCombo);
        UiKit.addFormRow(form, row, "Phương thức thanh toán", paymentMethodCombo);

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        content.add(formScroll, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(UiKit.secondaryButton("Hủy", dialog::dispose));
        btns.add(UiKit.primaryButton("Lưu toàn bộ thay đổi", () -> {
            try {
                User tech = (User) techCombo.getSelectedItem();
                AdminOrderForm f = new AdminOrderForm();
                f.setDeviceName(deviceNameField.getText());
                f.setModel(modelField.getText());
                f.setSerialNumber(serialField.getText());
                f.setServiceIds(serviceSelect.getSelectedServiceIds());
                f.setRequestedAt(dateTimeInput.toLocalDateTime());
                f.setFaultDescription(faultArea.getText());
                f.setBookingStatus((BookingStatus) bookingStatusCombo.getSelectedItem());
                f.setDecisionNote(decisionNoteField.getText());
                f.setTechnicianId(tech != null ? tech.getId() : null);
                f.setOrderStatus((RepairStatus) orderStatusCombo.getSelectedItem());
                f.setDiagnosis(diagnosisArea.getText());
                f.setRepairNote(repairNoteArea.getText());
                f.setEstimatedCost(UiKit.parseOptionalMoney(estimatedCostField.getText(), "chi phí dự kiến"));
                f.setQuoteStatus((QuoteStatus) quoteStatusCombo.getSelectedItem());
                f.setFinalCost(UiKit.parseOptionalMoney(finalCostField.getText(), "chi phí cuối cùng"));
                f.setPaymentStatus((PaymentStatus) paymentStatusCombo.getSelectedItem());
                f.setPaymentMethod((PaymentMethod) paymentMethodCombo.getSelectedItem());

                facade.updateOrderByAdmin(b.getId(), emailSupplier.get(), f);
                dialog.dispose();
                onDataChanged.run();
                UiKit.showInfo(this, "Đã cập nhật toàn bộ thông tin đơn #" + b.getId() + ".");
            } catch (IllegalArgumentException ex) {
                UiKit.showError(dialog, ex.getMessage());
            }
        }));
        content.add(btns, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setSize(720, 680);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void handleDelete() {
        AdminOrderView v = selectedView();
        if (v == null) return;
        Long id = v.booking().getId();
        if (!UiKit.confirm(this, "Xóa vĩnh viễn đơn #" + id + " (bao gồm phiếu sửa, lịch sử, thanh toán liên kết)?")) {
            return;
        }
        try {
            facade.deleteOrderByAdmin(id, emailSupplier.get());
            onDataChanged.run();
            UiKit.showInfo(this, "Đã xóa hoàn toàn đơn #" + id + ".");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private static class AdminOrderTableModel extends AbstractTableModel {
        private final String[] cols = {"Đơn", "Khách hàng", "Thiết bị", "Dịch vụ", "Đặt lịch", "KTV", "Sửa chữa", "Chi phí cuối"};
        private List<AdminOrderView> rows = new ArrayList<>();

        void setRows(List<AdminOrderView> data) { this.rows = data; fireTableDataChanged(); }
        AdminOrderView getAt(int row) { return rows.get(row); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            AdminOrderView v = rows.get(row);
            Booking b = v.booking();
            RepairOrder o = v.order();
            return switch (col) {
                case 0 -> "#" + b.getId();
                case 1 -> v.customer() != null ? v.customer().getFullName() : ("Khách #" + b.getCustomerId());
                case 2 -> v.device() != null ? v.device().getDeviceName() : ("#" + b.getDeviceId());
                case 3 -> v.serviceName();
                case 4 -> b.getStatus().label();
                case 5 -> o == null ? "—" : v.technicianName();
                case 6 -> o == null ? "—" : o.getStatus().label();
                case 7 -> o != null && o.getFinalCost() != null ? UiKit.formatMoney(o.getFinalCost()) : "—";
                default -> "";
            };
        }
    }
}
