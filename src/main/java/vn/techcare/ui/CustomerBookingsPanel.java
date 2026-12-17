package vn.techcare.ui;

import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingForm;
import vn.techcare.booking.BookingStatus;
import vn.techcare.catalog.Service;
import vn.techcare.device.Device;
import vn.techcare.payment.Payment;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.CustomerBookingView;
import vn.techcare.ui.TechCareFacade.HistoryView;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class CustomerBookingsPanel extends JPanel implements Refreshable {

    private final TechCareFacade facade;
    private final Supplier<String> emailSupplier;

    private final BookingTableModel tableModel = new BookingTableModel();
    private final JTable table = UiKit.styledTable(tableModel);
    private final JTextArea detailText = UiKit.textArea(16, false);

    private final JButton editBookingBtn;
    private final JButton deleteBookingBtn;
    private final JButton approveQuoteBtn;
    private final JButton rejectQuoteBtn;

    public CustomerBookingsPanel(TechCareFacade facade, Supplier<String> emailSupplier) {
        super(new BorderLayout(12, 12));
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel heading = new JLabel("Đặt và theo dõi lịch sửa chữa");
        heading.setFont(UiKit.FONT_H2);
        heading.setForeground(UiKit.NAVY);
        top.add(heading, BorderLayout.WEST);

        JButton newBookingBtn = UiKit.primaryButton("+ Đặt lịch sửa chữa", () -> openBookingDialog(null, null));
        top.add(newBookingBtn, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel detailCard = UiKit.card("Chi tiết đơn & Tiến độ sửa chữa");
        detailCard.add(UiKit.scrollArea(detailText), BorderLayout.CENTER);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionBar.setOpaque(false);
        editBookingBtn = UiKit.primaryButton("Chỉnh sửa đơn", this::handleEditBooking);
        deleteBookingBtn = UiKit.dangerButton("Xoá đơn", this::handleDeleteBooking);
        approveQuoteBtn = UiKit.successButton("Đồng ý báo giá", () -> handleQuoteDecision(QuoteStatus.APPROVED));
        rejectQuoteBtn = UiKit.dangerButton("Từ chối báo giá", () -> handleQuoteDecision(QuoteStatus.REJECTED));
        actionBar.add(editBookingBtn);
        actionBar.add(deleteBookingBtn);
        actionBar.add(rejectQuoteBtn);
        actionBar.add(approveQuoteBtn);
        detailCard.add(actionBar, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detailCard);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                renderSelectedDetail();
            }
        });
        renderSelectedDetail();
    }

    @Override
    public void refreshData() {
        String email = emailSupplier.get();
        if (email == null) return;
        Long prevId = selectedView() != null ? selectedView().booking().getId() : null;
        List<CustomerBookingView> list = facade.customerBookings(email);
        tableModel.setRows(list);
        if (prevId != null) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).booking().getId().equals(prevId)) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        } else if (!list.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }
        renderSelectedDetail();
    }

    public void openBookingDialog(CustomerBookingView editing, Long preselectedServiceId) {
        String email = emailSupplier.get();
        if (email == null) return;

        List<Service> services = facade.activeServices();
        if (services.isEmpty()) {
            UiKit.showError(this, "Hiện chưa có dịch vụ nào đang hoạt động để đặt lịch.");
            return;
        }

        boolean isEdit = editing != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        String dialogTitle = isEdit ? ("Chỉnh sửa đơn #" + editing.booking().getId()) : "Đặt lịch sửa chữa";
        JDialog dialog = new JDialog(owner, dialogTitle, true);
        JPanel content = UiKit.card("Thông tin máy và yêu cầu sửa chữa (giờ Việt Nam)");

        JTextField deviceNameField = UiKit.textField(22);
        JTextField modelField = UiKit.textField(22);
        JTextField serialField = UiKit.textField(22);

        ServiceSelectPanel serviceSelect = new ServiceSelectPanel(services);

        LocalDateTime suggested = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
                .plusDays(1).withHour(9).withMinute(0);
        DateTimeInputPanel dateTimeInput = new DateTimeInputPanel();
        JTextArea faultArea = UiKit.textArea(4, true);

        if (isEdit) {
            Device d = editing.device();
            Booking b = editing.booking();
            if (d != null) {
                deviceNameField.setText(d.getDeviceName());
                modelField.setText(d.getModel() != null ? d.getModel() : "");
                serialField.setText(d.getSerialNumber() != null ? d.getSerialNumber() : "");
            }
            serviceSelect.setSelectedServiceIds(b.getServiceIds());
            dateTimeInput.setDateTime(b.getRequestedAtLocal());
            faultArea.setText(b.getFaultDescription());
        } else {
            if (preselectedServiceId != null) {
                serviceSelect.setSelectedServiceIds(List.of(preselectedServiceId));
            }
            dateTimeInput.setDateTime(suggested);
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        UiKit.addFormRow(form, 0, "Tên máy / Thiết bị *", deviceNameField);
        UiKit.addFormRow(form, 1, "Model máy", modelField);
        UiKit.addFormRow(form, 2, "Số Serial (S/N)", serialField);
        UiKit.addFormRow(form, 3, "Dịch vụ *", serviceSelect);
        UiKit.addFormRow(form, 4, "Thời gian hẹn *", dateTimeInput);
        UiKit.addFormRow(form, 5, "Mô tả sơ qua tình trạng *", UiKit.scrollArea(faultArea));

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        content.add(formScroll, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(UiKit.secondaryButton("Hủy bỏ", dialog::dispose));
        btns.add(UiKit.primaryButton(isEdit ? "Lưu thay đổi" : "Gửi yêu cầu", () -> {
            try {
                BookingForm bookingForm = new BookingForm();
                bookingForm.setDeviceName(deviceNameField.getText());
                bookingForm.setModel(modelField.getText());
                bookingForm.setSerialNumber(serialField.getText());
                bookingForm.setServiceIds(serviceSelect.getSelectedServiceIds());
                bookingForm.setRequestedAt(dateTimeInput.toLocalDateTime());
                bookingForm.setFaultDescription(faultArea.getText());

                if (isEdit) {
                    facade.updateCustomerBooking(email, editing.booking().getId(), bookingForm);
                    dialog.dispose();
                    refreshData();
                    UiKit.showInfo(this, "Đã cập nhật đơn #" + editing.booking().getId() + ".");
                } else {
                    Long bookingId = facade.createBooking(email, bookingForm);
                    dialog.dispose();
                    refreshData();
                    UiKit.showInfo(this, "Đã gửi yêu cầu đặt lịch #" + bookingId + " thành công.");
                }
            } catch (IllegalArgumentException ex) {
                UiKit.showError(dialog, ex.getMessage());
            }
        }));
        content.add(btns, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setSize(620, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private CustomerBookingView selectedView() {
        int row = table.getSelectedRow();
        return row >= 0 && row < tableModel.getRowCount() ? tableModel.getAt(row) : null;
    }

    private void renderSelectedDetail() {
        CustomerBookingView view = selectedView();
        if (view == null) {
            detailText.setText("Chọn một đơn bên trái để xem chi tiết, hoặc bấm '+ Đặt lịch sửa chữa' để gửi yêu cầu mới.");
            editBookingBtn.setVisible(false);
            deleteBookingBtn.setVisible(false);
            approveQuoteBtn.setVisible(false);
            rejectQuoteBtn.setVisible(false);
            return;
        }

        Booking b = view.booking();
        Device d = view.device();
        RepairOrder o = view.order();
        Payment p = view.payment();

        StringBuilder sb = new StringBuilder();
        sb.append("=== ĐƠN ĐẶT LỊCH #").append(b.getId()).append(" ===\n");
        sb.append("Trạng thái đặt lịch: ").append(b.getStatus().label()).append("\n");
        sb.append("Thiết bị: ").append(view.deviceLabel()).append("\n");
        if (d != null && d.getSerialNumber() != null && !d.getSerialNumber().isBlank()) {
            sb.append("Số Serial (S/N): ").append(d.getSerialNumber()).append("\n");
        }
        sb.append("Dịch vụ đăng ký: ").append(view.serviceName()).append("\n");
        sb.append("Thời gian mong muốn: ").append(UiKit.formatDateTime(b.getRequestedAtLocal())).append("\n");
        sb.append("Mô tả tình trạng:\n").append(b.getFaultDescription()).append("\n");
        if (b.getDecisionNote() != null && !b.getDecisionNote().isBlank()) {
            sb.append("Ghi chú phản hồi: ").append(b.getDecisionNote()).append("\n");
        }

        if (o != null) {
            sb.append("\n=== PHIẾU SỬA CHỮA #").append(o.getId()).append(" ===\n");
            sb.append("Trạng thái sửa chữa: ").append(o.getStatus().label()).append("\n");
            sb.append("Kỹ thuật viên: ").append(view.technicianName() != null ? view.technicianName() : TechCareFacade.UNCLAIMED_TECH_LABEL).append("\n");
            sb.append("Chẩn đoán kỹ thuật: ").append(o.getDiagnosis() != null ? o.getDiagnosis() : "Nhân viên chưa cập nhật chẩn đoán.").append("\n");
            if (o.getRepairNote() != null && !o.getRepairNote().isBlank()) {
                sb.append("Phương thức sửa chữa: ").append(o.getRepairNote()).append("\n");
            }
            sb.append("Chi phí dự kiến: ").append(UiKit.formatMoney(o.getEstimatedCost())).append("\n");
            sb.append("Trạng thái báo giá: ").append(o.getQuoteStatus() != null ? o.getQuoteStatus().label() : "Chưa gửi báo giá").append("\n");
            sb.append("Chi phí cuối cùng: ").append(UiKit.formatMoney(o.getFinalCost())).append("\n");
            if (p != null) {
                sb.append("Thanh toán: ").append(p.getStatus().label())
                        .append(" - Phương thức: ").append(p.getMethod().label()).append("\n");
            }

            sb.append("\n--- Lịch sử xử lý ---\n");
            for (HistoryView hv : view.history()) {
                String transition = hv.entry().getOldStatus() == null
                        ? "Tạo phiếu -> " + hv.entry().getNewStatus().label()
                        : hv.entry().getOldStatus().label() + " -> " + hv.entry().getNewStatus().label();
                sb.append("• ").append(UiKit.formatDateTime(hv.entry().getCreatedAtLocal()))
                        .append(" | ").append(transition)
                        .append(" (").append(hv.actorName()).append(")");
                if (hv.entry().getNote() != null && !hv.entry().getNote().isBlank()) {
                    sb.append(": ").append(hv.entry().getNote());
                }
                sb.append("\n");
            }
        }

        detailText.setText(sb.toString());
        detailText.setCaretPosition(0);

        boolean isPending = b.getStatus() == BookingStatus.PENDING;
        editBookingBtn.setVisible(isPending);
        deleteBookingBtn.setVisible(isPending);
        boolean waitingQuote = o != null
                && o.getStatus() == RepairStatus.CONFIRMED
                && o.getQuoteStatus() == QuoteStatus.PENDING;
        approveQuoteBtn.setVisible(waitingQuote);
        rejectQuoteBtn.setVisible(waitingQuote);
    }

    private void handleEditBooking() {
        CustomerBookingView view = selectedView();
        if (view == null) return;
        openBookingDialog(view, null);
    }

    private void handleDeleteBooking() {
        CustomerBookingView view = selectedView();
        if (view == null) return;
        if (!UiKit.confirm(this, "Bạn có chắc muốn xoá đơn đặt lịch #" + view.booking().getId() + "?")) return;
        try {
            facade.deleteCustomerBooking(emailSupplier.get(), view.booking().getId());
            refreshData();
            UiKit.showInfo(this, "Đã xoá đơn đặt lịch.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handleQuoteDecision(QuoteStatus decision) {
        CustomerBookingView view = selectedView();
        if (view == null || view.order() == null) return;
        String actionText = decision == QuoteStatus.APPROVED ? "ĐỒNG Ý" : "TỪ CHỐI";
        if (!UiKit.confirm(this, "Xác nhận " + actionText + " báo giá "
                + UiKit.formatMoney(view.order().getEstimatedCost())
                + " cho phiếu #" + view.order().getId() + "?")) {
            return;
        }
        try {
            facade.decideQuote(emailSupplier.get(), view.order().getId(), decision);
            refreshData();
            UiKit.showInfo(this, "Đã ghi nhận quyết định báo giá của bạn.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private static class BookingTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã", "Thiết bị", "Dịch vụ", "Giờ hẹn", "Booking", "Tiến độ sửa"};
        private List<CustomerBookingView> rows = new ArrayList<>();

        void setRows(List<CustomerBookingView> data) {
            this.rows = data;
            fireTableDataChanged();
        }

        CustomerBookingView getAt(int row) { return rows.get(row); }

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return cols.length; }

        @Override
        public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            CustomerBookingView v = rows.get(row);
            return switch (col) {
                case 0 -> "#" + v.booking().getId();
                case 1 -> v.deviceLabel();
                case 2 -> v.serviceName();
                case 3 -> UiKit.formatDateTime(v.booking().getRequestedAtLocal());
                case 4 -> v.booking().getStatus().label();
                case 5 -> v.order() == null ? "—" : v.order().getStatus().label();
                default -> "";
            };
        }
    }
}
