package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingStatus;
import vn.techcare.device.Device;
import vn.techcare.payment.Payment;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.AdminOrderView;
import vn.techcare.user.User;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class AdminOrdersController implements Refreshable {

    private static final String FILTER_ALL = "Tất cả đơn";
    private static final String FILTER_PENDING = "Chờ duyệt (PENDING)";

    @FXML private ComboBox<Object> filterCombo;
    @FXML private TableView<AdminOrderView> table;
    @FXML private TableColumn<AdminOrderView, String> idCol;
    @FXML private TableColumn<AdminOrderView, String> customerCol;
    @FXML private TableColumn<AdminOrderView, String> deviceCol;
    @FXML private TableColumn<AdminOrderView, String> serviceCol;
    @FXML private TableColumn<AdminOrderView, String> bookingStatusCol;
    @FXML private TableColumn<AdminOrderView, String> techCol;
    @FXML private TableColumn<AdminOrderView, String> repairStatusCol;
    @FXML private TableColumn<AdminOrderView, String> finalCostCol;
    @FXML private TextArea detailText;
    @FXML private Button deleteBtn;
    @FXML private Button editBtn;

    private TechCareFacade facade;
    private Supplier<String> emailSupplier;
    private Runnable onDataChanged;
    private List<AdminOrderView> allOrders = new ArrayList<>();

    @FXML
    private void initialize() {
        UiKit.setupColumn(idCol, v -> "#" + v.booking().getId());
        UiKit.setupColumn(customerCol, v -> v.customer() != null ? v.customer().getFullName() : ("Khách #" + v.booking().getCustomerId()));
        UiKit.setupColumn(deviceCol, v -> v.device() != null ? v.device().getDeviceName() : ("#" + v.booking().getDeviceId()));
        UiKit.setupColumn(serviceCol, AdminOrderView::serviceName);
        UiKit.setupColumn(bookingStatusCol, v -> v.booking().getStatus().label());
        UiKit.setupColumn(techCol, v -> v.order() == null ? "—" : v.technicianName());
        UiKit.setupColumn(repairStatusCol, v -> v.order() == null ? "—" : v.order().getStatus().label());
        UiKit.setupColumn(finalCostCol, v -> v.order() != null && v.order().getFinalCost() != null ? UiKit.formatMoney(v.order().getFinalCost()) : "—");

        filterCombo.getItems().addAll(FILTER_ALL, FILTER_PENDING);
        filterCombo.getItems().addAll(java.util.Arrays.asList(RepairStatus.values()));
        UiKit.setupCombo(filterCombo, FILTER_ALL,
                item -> item instanceof RepairStatus rs ? "Phiếu: " + rs.label() : item.toString());
        filterCombo.getSelectionModel().selectFirst();
        filterCombo.setOnAction(e -> applyFilter());

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, val) -> renderSelected());
        renderSelected();
    }

    public void initData(TechCareFacade facade, Supplier<String> emailSupplier, Runnable onDataChanged) {
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.onDataChanged = onDataChanged;
    }

    @Override
    public void refreshData() {
        String email = emailSupplier.get();
        if (email == null) return;
        Long selectedId = selectedView() != null ? selectedView().booking().getId() : null;
        allOrders = facade.adminAllOrders(email);
        applyFilter();
        UiKit.restoreSelection(table, selectedId == null ? null : v -> v.booking().getId().equals(selectedId));
        renderSelected();
    }

    private void applyFilter() {
        Object selected = filterCombo.getValue();
        List<AdminOrderView> filtered;
        if (selected == null || FILTER_ALL.equals(selected)) {
            filtered = allOrders;
        } else if (FILTER_PENDING.equals(selected)) {
            filtered = allOrders.stream().filter(v -> v.booking().getStatus() == BookingStatus.PENDING).toList();
        } else if (selected instanceof RepairStatus rs) {
            filtered = allOrders.stream().filter(v -> v.order() != null && v.order().getStatus() == rs).toList();
        } else {
            filtered = allOrders;
        }
        table.getItems().setAll(filtered);
        if (!filtered.isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
            table.getSelectionModel().selectFirst();
        }
        renderSelected();
    }

    private AdminOrderView selectedView() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void renderSelected() {
        AdminOrderView v = selectedView();
        if (v == null) {
            detailText.setText("Chọn một đơn bên trái để xem chi tiết, chỉnh sửa hoặc xoá toàn bộ đơn.");
            editBtn.setDisable(true);
            deleteBtn.setDisable(true);
            return;
        }
        editBtn.setDisable(false);
        deleteBtn.setDisable(false);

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
            UiKit.appendHistory(sb, v.history());
        }
        detailText.setText(sb.toString());
        detailText.positionCaret(0);
    }

    @FXML
    private void handleEdit() {
        AdminOrderView v = selectedView();
        if (v == null) return;

        UiKit.LoadedView<AdminOrderEditDialogController> dialogView = UiKit.loadFxml("/fxml/AdminOrderEditDialog.fxml");
        Stage dialogStage = UiKit.createModalStage(
                UiKit.windowOf(table),
                "Admin chỉnh sửa toàn bộ thông tin đơn #" + v.booking().getId(),
                dialogView.root(),
                740,
                700
        );
        dialogView.controller().initData(facade, emailSupplier.get(), v, dialogStage, () -> {
            onDataChanged.run();
            UiKit.showInfo(UiKit.windowOf(table), "Đã cập nhật toàn bộ thông tin đơn #" + v.booking().getId() + ".");
        });
        dialogStage.showAndWait();
    }

    @FXML
    private void handleDelete() {
        AdminOrderView v = selectedView();
        if (v == null) return;
        Long id = v.booking().getId();
        if (!UiKit.confirm(UiKit.windowOf(table),
                "Xóa vĩnh viễn đơn #" + id + " (bao gồm phiếu sửa, lịch sử, thanh toán liên kết)?")) {
            return;
        }
        try {
            facade.deleteOrderByAdmin(id, emailSupplier.get());
            onDataChanged.run();
            UiKit.showInfo(UiKit.windowOf(table), "Đã xóa hoàn toàn đơn #" + id + ".");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }
}
