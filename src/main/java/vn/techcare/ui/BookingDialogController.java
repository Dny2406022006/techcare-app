package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingForm;
import vn.techcare.catalog.Service;
import vn.techcare.device.Device;
import vn.techcare.ui.TechCareFacade.CustomerBookingView;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;

public class BookingDialogController {

    @FXML private TextField deviceNameField;
    @FXML private TextField modelField;
    @FXML private TextField serialField;
    @FXML private StackPane serviceSelectSlot;
    @FXML private StackPane dateTimeSlot;
    @FXML private TextArea faultArea;
    @FXML private Button submitBtn;

    private TechCareFacade facade;
    private String customerEmail;
    private CustomerBookingView editing;
    private Stage stage;
    private Consumer<Long> onSaved;
    private ServiceSelectControl serviceSelect;
    private DateTimeInputControl dateTimeInput;

    public void initData(TechCareFacade facade,
                         String customerEmail,
                         List<Service> services,
                         CustomerBookingView editing,
                         Long preselectedServiceId,
                         Stage stage,
                         Consumer<Long> onSaved) {
        this.facade = facade;
        this.customerEmail = customerEmail;
        this.editing = editing;
        this.stage = stage;
        this.onSaved = onSaved;

        this.serviceSelect = new ServiceSelectControl(services);
        this.dateTimeInput = new DateTimeInputControl();
        serviceSelectSlot.getChildren().setAll(serviceSelect);
        dateTimeSlot.getChildren().setAll(dateTimeInput);

        if (editing != null) {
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
            submitBtn.setText("Lưu thay đổi");
        } else {
            if (preselectedServiceId != null) {
                serviceSelect.setSelectedServiceIds(List.of(preselectedServiceId));
            }
            LocalDateTime suggested = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
                    .plusDays(1).withHour(9).withMinute(0);
            dateTimeInput.setDateTime(suggested);
            submitBtn.setText("Gửi yêu cầu");
        }
    }

    @FXML
    private void handleCancel() {
        stage.close();
    }

    @FXML
    private void handleSubmit() {
        try {
            BookingForm form = new BookingForm();
            form.setDeviceName(deviceNameField.getText());
            form.setModel(modelField.getText());
            form.setSerialNumber(serialField.getText());
            form.setServiceIds(serviceSelect.getSelectedServiceIds());
            form.setRequestedAt(dateTimeInput.toLocalDateTime());
            form.setFaultDescription(faultArea.getText());

            Long savedId;
            if (editing != null) {
                savedId = editing.booking().getId();
                facade.updateCustomerBooking(customerEmail, savedId, form);
            } else {
                savedId = facade.createBooking(customerEmail, form);
            }
            stage.close();
            if (onSaved != null) {
                onSaved.accept(savedId);
            }
        } catch (IllegalArgumentException ex) {
            UiKit.showError(stage, ex.getMessage());
        }
    }
}
