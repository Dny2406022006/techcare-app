package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentForm;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.repair.DiagnosisForm;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.StaffOrderView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class StaffRepairOrdersController implements Refreshable {

    @FXML private ComboBox<RepairStatus> statusFilter;
    @FXML private TableView<StaffOrderView> table;
    @FXML private TableColumn<StaffOrderView, String> idCol;
    @FXML private TableColumn<StaffOrderView, String> customerCol;
    @FXML private TableColumn<StaffOrderView, String> deviceCol;
    @FXML private TableColumn<StaffOrderView, String> statusCol;
    @FXML private TableColumn<StaffOrderView, String> quoteCol;
    @FXML private TableColumn<StaffOrderView, String> costCol;

    @FXML private TextArea summaryArea;
    @FXML private VBox diagnosisCard;
    @FXML private TextArea diagnosisArea;
    @FXML private TextArea repairNoteArea;
    @FXML private TextField estimatedCostField;
    @FXML private VBox startRepairCard;
    @FXML private Label startHintLabel;
    @FXML private Button startRepairBtn;
    @FXML private VBox paymentCard;
    @FXML private TextField finalCostField;
    @FXML private ComboBox<PaymentMethod> paymentMethodCombo;
    @FXML private CheckBox paidCheckBox;
    @FXML private Button savePaymentBtn;
    @FXML private Button completeOrderBtn;
    @FXML private VBox cancelCard;
    @FXML private TextField cancelNoteField;

    private TechCareFacade facade;
    private Supplier<String> emailSupplier;
    private List<StaffOrderView> allOrders = new ArrayList<>();

    @FXML
    private void initialize() {
        UiKit.setupColumn(idCol, v -> "#" + v.order().getBookingId());
        UiKit.setupColumn(customerCol, StaffOrderView::customerLabel);
        UiKit.setupColumn(deviceCol, StaffOrderView::deviceLabel);
        UiKit.setupColumn(statusCol, v -> v.order().getStatus().label());
        UiKit.setupColumn(quoteCol, v -> v.order().getQuoteStatus() != null ? v.order().getQuoteStatus().label() : "Chưa báo giá");
        UiKit.setupColumn(costCol, v -> v.order().getFinalCost() != null ? UiKit.formatMoney(v.order().getFinalCost()) : "—");

        statusFilter.getItems().add(null);
        statusFilter.getItems().addAll(RepairStatus.values());
        UiKit.setupCombo(statusFilter, "Tất cả trạng thái", RepairStatus::label);
        statusFilter.getSelectionModel().selectFirst();
        statusFilter.setOnAction(e -> applyFilter());

        paymentMethodCombo.getItems().addAll(PaymentMethod.values());
        UiKit.setupCombo(paymentMethodCombo, "-- Chọn --", PaymentMethod::label);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, val) -> renderSelected());
        renderSelected();
    }

    public void initData(TechCareFacade facade, Supplier<String> emailSupplier) {
        this.facade = facade;
        this.emailSupplier = emailSupplier;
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
        } else if (!table.getItems().isEmpty()) {
            table.getSelectionModel().selectFirst();
        }
        renderSelected();
    }

    public void selectOrderById(Long orderId) {
        if (orderId == null) return;
        if (statusFilter.getValue() != null) {
            statusFilter.setValue(null);
        }
        table.getItems().stream()
                .filter(v -> v.order().getId().equals(orderId))
                .findFirst()
                .ifPresent(v -> {
                    table.getSelectionModel().select(v);
                    renderSelected();
                });
    }

    private void applyFilter() {
        RepairStatus filter = statusFilter.getValue();
        List<StaffOrderView> filtered = filter == null
                ? allOrders
                : allOrders.stream().filter(v -> v.order().getStatus() == filter).toList();
        table.getItems().setAll(filtered);
        if (!filtered.isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
            table.getSelectionModel().selectFirst();
        }
        renderSelected();
    }

    private StaffOrderView selectedView() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void renderSelected() {
        StaffOrderView v = selectedView();
        if (v == null) {
            summaryArea.setText("Bạn chưa nhận đơn nào (hoặc chọn một đơn đã nhận bên trái để báo giá, xem phản hồi khách và cập nhật tiến độ).");
            UiKit.setManagedVisible(diagnosisCard, false);
            UiKit.setManagedVisible(startRepairCard, false);
            UiKit.setManagedVisible(paymentCard, false);
            UiKit.setManagedVisible(cancelCard, false);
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
        UiKit.appendHistory(sb, v.history());

        summaryArea.setText(sb.toString());
        summaryArea.positionCaret(0);

        boolean activeOrder = o.getStatus() == RepairStatus.CONFIRMED || o.getStatus() == RepairStatus.IN_PROGRESS;
        boolean canDiagnose = o.getStatus() == RepairStatus.CONFIRMED
                && (o.getQuoteStatus() == null || o.getQuoteStatus() == QuoteStatus.REJECTED);
        UiKit.setManagedVisible(diagnosisCard, canDiagnose);
        if (canDiagnose) {
            diagnosisArea.setText(o.getDiagnosis() != null ? o.getDiagnosis() : "");
            repairNoteArea.setText(o.getRepairNote() != null ? o.getRepairNote() : "");
            estimatedCostField.setText(o.getEstimatedCost() != null ? o.getEstimatedCost().toPlainString() : "");
        }

        boolean quoteApproved = o.getStatus() == RepairStatus.CONFIRMED && o.getQuoteStatus() == QuoteStatus.APPROVED;
        UiKit.setManagedVisible(startRepairCard, quoteApproved);
        if (quoteApproved) {
            startRepairBtn.setDisable(false);
            startHintLabel.setText("Khách đã đồng ý báo giá. Có thể bấm bắt đầu sửa chữa.");
        }

        boolean inProgress = o.getStatus() == RepairStatus.IN_PROGRESS;
        UiKit.setManagedVisible(paymentCard, inProgress);
        if (inProgress) {
            finalCostField.setText(o.getFinalCost() != null
                    ? o.getFinalCost().toPlainString()
                    : (o.getEstimatedCost() != null ? o.getEstimatedCost().toPlainString() : ""));
            paymentMethodCombo.setValue(p != null ? p.getMethod() : PaymentMethod.CASH);
            boolean alreadyPaid = p != null && p.getStatus() == PaymentStatus.PAID;
            paidCheckBox.setSelected(alreadyPaid);
            finalCostField.setEditable(!alreadyPaid);
            paymentMethodCombo.setDisable(alreadyPaid);
            paidCheckBox.setDisable(alreadyPaid);
            savePaymentBtn.setDisable(alreadyPaid);
            completeOrderBtn.setDisable(!(alreadyPaid && o.getFinalCost() != null));
        }

        UiKit.setManagedVisible(cancelCard, activeOrder);
    }

    @FXML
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
            UiKit.showInfo(UiKit.windowOf(table), "Đã lưu phương thức sửa chữa và gửi báo giá cho khách hàng.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }

    @FXML
    private void handleStartRepair() {
        StaffOrderView v = selectedView();
        String note = v != null ? "Bắt đầu sửa chữa (KTV: " + v.technicianName() + ")." : "Bắt đầu sửa chữa.";
        transitionOrder(RepairStatus.IN_PROGRESS, note);
    }

    @FXML
    private void handlePayment() {
        StaffOrderView v = selectedView();
        if (v == null) return;
        try {
            PaymentForm form = new PaymentForm();
            form.setFinalCost(UiKit.parseMoney(finalCostField.getText(), "chi phí cuối cùng"));
            form.setMethod(paymentMethodCombo.getValue());
            form.setPaid(paidCheckBox.isSelected());
            facade.recordPayment(v.order().getId(), emailSupplier.get(), form);
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã lưu thông tin chi phí và thanh toán.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }

    @FXML
    private void handleCompleteOrder() {
        transitionOrder(RepairStatus.COMPLETED, "Hoàn tất sửa chữa và bàn giao.");
    }

    private void transitionOrder(RepairStatus target, String defaultNote) {
        StaffOrderView v = selectedView();
        if (v == null) return;
        if (!UiKit.confirm(UiKit.windowOf(table),
                "Chuyển phiếu #" + v.order().getId() + " sang trạng thái '" + target.label() + "'?")) {
            return;
        }
        try {
            facade.transitionOrder(v.order().getId(), emailSupplier.get(), target, defaultNote);
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã cập nhật trạng thái phiếu sang " + target.label() + ".");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        StaffOrderView v = selectedView();
        if (v == null) return;
        String note = cancelNoteField.getText();
        if (note == null || note.isBlank()) {
            UiKit.showError(UiKit.windowOf(table), "Vui lòng nhập lý do hủy phiếu.");
            return;
        }
        if (!UiKit.confirm(UiKit.windowOf(table),
                "Bạn có chắc muốn HỦY phiếu sửa chữa #" + v.order().getId() + "?")) {
            return;
        }
        try {
            facade.transitionOrder(v.order().getId(), emailSupplier.get(), RepairStatus.CANCELLED, note);
            cancelNoteField.clear();
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã hủy phiếu sửa chữa.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }
}
