package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingStatus;
import vn.techcare.catalog.Service;
import vn.techcare.device.Device;
import vn.techcare.payment.Payment;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.CustomerBookingView;

import java.util.List;
import java.util.function.Supplier;

public class CustomerBookingsController implements Refreshable {

    @FXML private TableView<CustomerBookingView> table;
    @FXML private TableColumn<CustomerBookingView, String> idCol;
    @FXML private TableColumn<CustomerBookingView, String> deviceCol;
    @FXML private TableColumn<CustomerBookingView, String> serviceCol;
    @FXML private TableColumn<CustomerBookingView, String> timeCol;
    @FXML private TableColumn<CustomerBookingView, String> bookingStatusCol;
    @FXML private TableColumn<CustomerBookingView, String> repairStatusCol;
    @FXML private TextArea detailText;
    @FXML private Button editBookingBtn;
    @FXML private Button deleteBookingBtn;
    @FXML private Button rejectQuoteBtn;
    @FXML private Button approveQuoteBtn;

    private TechCareFacade facade;
    private Supplier<String> emailSupplier;

    @FXML
    private void initialize() {
        UiKit.setupColumn(idCol, v -> "#" + v.booking().getId());
        UiKit.setupColumn(deviceCol, CustomerBookingView::deviceLabel);
        UiKit.setupColumn(serviceCol, CustomerBookingView::serviceName);
        UiKit.setupColumn(timeCol, v -> UiKit.formatDateTime(v.booking().getRequestedAtLocal()));
        UiKit.setupColumn(bookingStatusCol, v -> v.booking().getStatus().label());
        UiKit.setupColumn(repairStatusCol, v -> v.order() == null ? "—" : v.order().getStatus().label());

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, val) -> renderSelectedDetail());
        renderSelectedDetail();
    }

    public void initData(TechCareFacade facade, Supplier<String> emailSupplier) {
        this.facade = facade;
        this.emailSupplier = emailSupplier;
    }

    @Override
    public void refreshData() {
        String email = emailSupplier.get();
        if (email == null) return;
        Long prevId = selectedView() != null ? selectedView().booking().getId() : null;
        List<CustomerBookingView> list = facade.customerBookings(email);
        table.getItems().setAll(list);
        UiKit.restoreSelection(table, prevId == null ? null : v -> v.booking().getId().equals(prevId));
        renderSelectedDetail();
    }

    @FXML
    private void handleNewBooking() {
        openBookingDialog(null, null);
    }

    public void openBookingDialog(CustomerBookingView editing, Long preselectedServiceId) {
        String email = emailSupplier.get();
        if (email == null) return;

        List<Service> services = facade.activeServices();
        if (services.isEmpty()) {
            UiKit.showError(UiKit.windowOf(table), "Hiện chưa có dịch vụ nào đang hoạt động để đặt lịch.");
            return;
        }

        UiKit.LoadedView<BookingDialogController> view = UiKit.loadFxml("/fxml/BookingDialog.fxml");
        String title = editing != null ? ("Chỉnh sửa đơn #" + editing.booking().getId()) : "Đặt lịch sửa chữa";
        Stage dialogStage = UiKit.createModalStage(UiKit.windowOf(table), title, view.root(), 640, 500);
        view.controller().initData(facade, email, services, editing, preselectedServiceId, dialogStage, savedId -> {
            refreshData();
            String msg = editing != null
                    ? "Đã cập nhật đơn #" + editing.booking().getId() + "."
                    : "Đã gửi yêu cầu đặt lịch #" + savedId + " thành công.";
            UiKit.showInfo(UiKit.windowOf(table), msg);
        });
        dialogStage.showAndWait();
    }

    private CustomerBookingView selectedView() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void renderSelectedDetail() {
        CustomerBookingView view = selectedView();
        if (view == null) {
            detailText.setText("Chọn một đơn bên trái để xem chi tiết, hoặc bấm '+ Đặt lịch sửa chữa' để gửi yêu cầu mới.");
            UiKit.setManagedVisible(editBookingBtn, false);
            UiKit.setManagedVisible(deleteBookingBtn, false);
            UiKit.setManagedVisible(approveQuoteBtn, false);
            UiKit.setManagedVisible(rejectQuoteBtn, false);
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
            UiKit.appendHistory(sb, view.history());
        }

        detailText.setText(sb.toString());
        detailText.positionCaret(0);

        boolean isPending = b.getStatus() == BookingStatus.PENDING;
        UiKit.setManagedVisible(editBookingBtn, isPending);
        UiKit.setManagedVisible(deleteBookingBtn, isPending);

        boolean waitingQuote = o != null
                && o.getStatus() == RepairStatus.CONFIRMED
                && o.getQuoteStatus() == QuoteStatus.PENDING;
        UiKit.setManagedVisible(approveQuoteBtn, waitingQuote);
        UiKit.setManagedVisible(rejectQuoteBtn, waitingQuote);
    }

    @FXML
    private void handleEditBooking() {
        CustomerBookingView view = selectedView();
        if (view != null) {
            openBookingDialog(view, null);
        }
    }

    @FXML
    private void handleDeleteBooking() {
        CustomerBookingView view = selectedView();
        if (view == null) return;
        if (!UiKit.confirm(UiKit.windowOf(table), "Bạn có chắc muốn xoá đơn đặt lịch #" + view.booking().getId() + "?")) {
            return;
        }
        try {
            facade.deleteCustomerBooking(emailSupplier.get(), view.booking().getId());
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã xoá đơn đặt lịch.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }

    @FXML
    private void handleApproveQuote() {
        decideQuote(QuoteStatus.APPROVED);
    }

    @FXML
    private void handleRejectQuote() {
        decideQuote(QuoteStatus.REJECTED);
    }

    private void decideQuote(QuoteStatus decision) {
        CustomerBookingView view = selectedView();
        if (view == null || view.order() == null) return;
        String actionText = decision == QuoteStatus.APPROVED ? "ĐỒNG Ý" : "TỪ CHỐI";
        if (!UiKit.confirm(UiKit.windowOf(table), "Xác nhận " + actionText + " báo giá "
                + UiKit.formatMoney(view.order().getEstimatedCost())
                + " cho phiếu #" + view.order().getId() + "?")) {
            return;
        }
        try {
            facade.decideQuote(emailSupplier.get(), view.order().getId(), decision);
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã ghi nhận quyết định báo giá của bạn.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }
}
