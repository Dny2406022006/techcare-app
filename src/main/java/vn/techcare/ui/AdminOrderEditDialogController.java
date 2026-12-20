package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingStatus;
import vn.techcare.device.Device;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.repair.AdminOrderForm;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairStatus;
import vn.techcare.ui.TechCareFacade.AdminOrderView;
import vn.techcare.user.User;

public class AdminOrderEditDialogController {

    @FXML private TextField deviceNameField;
    @FXML private TextField modelField;
    @FXML private TextField serialField;
    @FXML private StackPane serviceSelectSlot;
    @FXML private StackPane dateTimeSlot;
    @FXML private TextArea faultArea;
    @FXML private ComboBox<BookingStatus> bookingStatusCombo;
    @FXML private TextField decisionNoteField;
    @FXML private ComboBox<User> techCombo;
    @FXML private ComboBox<RepairStatus> orderStatusCombo;
    @FXML private TextArea diagnosisArea;
    @FXML private TextArea repairNoteArea;
    @FXML private TextField estimatedCostField;
    @FXML private ComboBox<QuoteStatus> quoteStatusCombo;
    @FXML private TextField finalCostField;
    @FXML private ComboBox<PaymentStatus> paymentStatusCombo;
    @FXML private ComboBox<PaymentMethod> paymentMethodCombo;

    private TechCareFacade facade;
    private String adminEmail;
    private Long bookingId;
    private Stage stage;
    private Runnable onSaved;
    private ServiceSelectControl serviceSelect;
    private DateTimeInputControl dateTimeInput;

    public void initData(TechCareFacade facade,
                         String adminEmail,
                         AdminOrderView view,
                         Stage stage,
                         Runnable onSaved) {
        this.facade = facade;
        this.adminEmail = adminEmail;
        this.bookingId = view.booking().getId();
        this.stage = stage;
        this.onSaved = onSaved;

        Booking b = view.booking();
        Device d = view.device();
        RepairOrder o = view.order();
        Payment p = view.payment();

        if (d != null) {
            deviceNameField.setText(d.getDeviceName());
            modelField.setText(d.getModel() != null ? d.getModel() : "");
            serialField.setText(d.getSerialNumber() != null ? d.getSerialNumber() : "");
        }

        serviceSelect = new ServiceSelectControl(facade.allServices());
        serviceSelect.setSelectedServiceIds(b.getServiceIds());
        serviceSelectSlot.getChildren().setAll(serviceSelect);

        dateTimeInput = new DateTimeInputControl();
        dateTimeInput.setDateTime(b.getRequestedAtLocal());
        dateTimeSlot.getChildren().setAll(dateTimeInput);

        faultArea.setText(b.getFaultDescription());

        bookingStatusCombo.getItems().addAll(BookingStatus.values());
        UiKit.setupCombo(bookingStatusCombo, "-- Chọn --", BookingStatus::label);
        bookingStatusCombo.setValue(b.getStatus());

        decisionNoteField.setText(b.getDecisionNote() != null ? b.getDecisionNote() : "");

        techCombo.getItems().add(null);
        techCombo.getItems().addAll(facade.assignableStaff());
        UiKit.setupCombo(techCombo, TechCareFacade.UNCLAIMED_TECH_LABEL,
                u -> u.getFullName() + " (" + u.getRole().label() + ")");
        if (o != null && o.getTechnicianId() != null) {
            techCombo.getItems().stream()
                    .filter(u -> u != null && u.getId().equals(o.getTechnicianId()))
                    .findFirst()
                    .ifPresent(techCombo::setValue);
        }

        orderStatusCombo.getItems().addAll(RepairStatus.values());
        UiKit.setupCombo(orderStatusCombo, "-- Chọn --", RepairStatus::label);
        if (o != null) {
            orderStatusCombo.setValue(o.getStatus());
        }

        quoteStatusCombo.getItems().add(null);
        quoteStatusCombo.getItems().addAll(QuoteStatus.values());
        UiKit.setupCombo(quoteStatusCombo, "Chưa gửi báo giá", QuoteStatus::label);

        paymentStatusCombo.getItems().add(null);
        paymentStatusCombo.getItems().addAll(PaymentStatus.values());
        UiKit.setupCombo(paymentStatusCombo, "Chưa ghi nhận thanh toán", PaymentStatus::label);

        paymentMethodCombo.getItems().addAll(PaymentMethod.values());
        UiKit.setupCombo(paymentMethodCombo, "-- Chọn --", PaymentMethod::label);

        if (o != null) {
            diagnosisArea.setText(o.getDiagnosis() != null ? o.getDiagnosis() : "");
            repairNoteArea.setText(o.getRepairNote() != null ? o.getRepairNote() : "");
            estimatedCostField.setText(o.getEstimatedCost() != null ? o.getEstimatedCost().toPlainString() : "");
            quoteStatusCombo.setValue(o.getQuoteStatus());
            finalCostField.setText(o.getFinalCost() != null ? o.getFinalCost().toPlainString() : "");
        }
        if (p != null) {
            paymentStatusCombo.setValue(p.getStatus());
            paymentMethodCombo.setValue(p.getMethod());
        }
    }

    @FXML
    private void handleCancel() {
        stage.close();
    }

    @FXML
    private void handleSave() {
        try {
            User tech = techCombo.getValue();
            AdminOrderForm f = new AdminOrderForm();
            f.setDeviceName(deviceNameField.getText());
            f.setModel(modelField.getText());
            f.setSerialNumber(serialField.getText());
            f.setServiceIds(serviceSelect.getSelectedServiceIds());
            f.setRequestedAt(dateTimeInput.toLocalDateTime());
            f.setFaultDescription(faultArea.getText());
            f.setBookingStatus(bookingStatusCombo.getValue());
            f.setDecisionNote(decisionNoteField.getText());
            f.setTechnicianId(tech != null ? tech.getId() : null);
            f.setOrderStatus(orderStatusCombo.getValue());
            f.setDiagnosis(diagnosisArea.getText());
            f.setRepairNote(repairNoteArea.getText());
            f.setEstimatedCost(UiKit.parseOptionalMoney(estimatedCostField.getText(), "chi phí dự kiến"));
            f.setQuoteStatus(quoteStatusCombo.getValue());
            f.setFinalCost(UiKit.parseOptionalMoney(finalCostField.getText(), "chi phí cuối cùng"));
            f.setPaymentStatus(paymentStatusCombo.getValue());
            f.setPaymentMethod(paymentMethodCombo.getValue());

            facade.updateOrderByAdmin(bookingId, adminEmail, f);
            stage.close();
            if (onSaved != null) {
                onSaved.run();
            }
        } catch (IllegalArgumentException ex) {
            UiKit.showError(stage, ex.getMessage());
        }
    }
}
