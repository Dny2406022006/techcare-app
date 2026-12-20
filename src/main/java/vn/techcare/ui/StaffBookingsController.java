package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import vn.techcare.booking.Booking;
import vn.techcare.ui.TechCareFacade.StaffBookingView;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class StaffBookingsController implements Refreshable {

    @FXML private HBox bannerPanel;
    @FXML private Label bannerLabel;
    @FXML private TableView<StaffBookingView> table;
    @FXML private TableColumn<StaffBookingView, String> idCol;
    @FXML private TableColumn<StaffBookingView, String> deviceCol;
    @FXML private TableColumn<StaffBookingView, String> serviceCol;
    @FXML private TableColumn<StaffBookingView, String> timeCol;
    @FXML private TableColumn<StaffBookingView, String> techCol;
    @FXML private TextArea detailText;
    @FXML private GridPane rejectForm;
    @FXML private TextField rejectReasonField;
    @FXML private Label claimedNoticeLabel;
    @FXML private Button rejectBtn;
    @FXML private Button claimBtn;

    private TechCareFacade facade;
    private Supplier<String> emailSupplier;
    private boolean isAdmin;
    private Consumer<Long> onOrderClaimed;
    private Runnable onQueueChanged;
    private int unclaimedCount;

    @FXML
    private void initialize() {
        UiKit.setupColumn(idCol, v -> "#" + v.booking().getId());
        UiKit.setupColumn(deviceCol, StaffBookingView::deviceLabel);
        UiKit.setupColumn(serviceCol, StaffBookingView::serviceName);
        UiKit.setupColumn(timeCol, v -> UiKit.formatDateTime(v.booking().getRequestedAtLocal()));
        UiKit.setupColumn(techCol, StaffBookingsController::techDisplay);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, val) -> renderSelected());
    }

    public void initData(TechCareFacade facade,
                         Supplier<String> emailSupplier,
                         boolean isAdmin,
                         Consumer<Long> onOrderClaimed,
                         Runnable onQueueChanged) {
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.isAdmin = isAdmin;
        this.onOrderClaimed = onOrderClaimed;
        this.onQueueChanged = onQueueChanged;
        renderSelected();
    }

    @Override
    public void refreshData() {
        Long prevId = selected() != null ? selected().booking().getId() : null;
        List<StaffBookingView> feed = facade.incomingBookings();
        unclaimedCount = (int) feed.stream().filter(StaffBookingView::claimable).count();

        bannerPanel.getStyleClass().removeAll("banner-info", "banner-muted");
        bannerLabel.getStyleClass().removeAll("banner-info-text", "banner-muted-text");
        if (unclaimedCount == 0) {
            bannerPanel.getStyleClass().add("banner-muted");
            bannerLabel.getStyleClass().add("banner-muted-text");
            bannerLabel.setText("Hiện không có đơn mới chờ nhận (bên dưới là lịch sử các đơn đặt lịch).");
        } else {
            bannerPanel.getStyleClass().add("banner-info");
            bannerLabel.getStyleClass().add("banner-info-text");
            bannerLabel.setText("THÔNG BÁO: Có " + unclaimedCount + " đơn đặt lịch mới chưa có kỹ thuật viên nhận.");
        }

        table.getItems().setAll(feed);
        UiKit.restoreSelection(table, prevId == null ? null : v -> v.booking().getId().equals(prevId));
        renderSelected();
        if (onQueueChanged != null) {
            onQueueChanged.run();
        }
    }

    public int incomingCount() {
        return unclaimedCount;
    }

    private StaffBookingView selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private static String techDisplay(StaffBookingView v) {
        if (v.technicianName() != null) {
            return v.technicianName();
        }
        return v.claimable() ? TechCareFacade.UNCLAIMED_TECH_LABEL : "Đã hủy";
    }

    private void renderSelected() {
        StaffBookingView v = selected();
        if (v == null) {
            detailText.setText("Chọn một đơn trong danh sách bên trái để xem chi tiết.");
            UiKit.setManagedVisible(claimedNoticeLabel, false);
            UiKit.setManagedVisible(claimBtn, false);
            UiKit.setManagedVisible(rejectBtn, false);
            UiKit.setManagedVisible(rejectForm, false);
            return;
        }
        Booking b = v.booking();
        detailText.setText("Mã đơn: #" + b.getId()
                + "\nThiết bị: " + v.deviceLabel()
                + "\nDịch vụ: " + v.serviceName()
                + "\nThời gian hẹn: " + UiKit.formatDateTime(b.getRequestedAtLocal())
                + "\nKỹ thuật viên: " + techDisplay(v)
                + "\n\nMô tả tình trạng máy:\n" + b.getFaultDescription());
        detailText.positionCaret(0);

        if (v.claimable()) {
            UiKit.setManagedVisible(claimedNoticeLabel, false);
            UiKit.setManagedVisible(claimBtn, true);
            UiKit.setManagedVisible(rejectBtn, isAdmin);
            UiKit.setManagedVisible(rejectForm, isAdmin);
        } else if (v.technicianName() != null) {
            UiKit.setManagedVisible(claimBtn, false);
            UiKit.setManagedVisible(rejectBtn, false);
            UiKit.setManagedVisible(rejectForm, false);
            claimedNoticeLabel.getStyleClass().remove("muted-label");
            claimedNoticeLabel.getStyleClass().add("notice-label");
            claimedNoticeLabel.setText("Đơn này đã được " + v.technicianName() + " nhận");
            UiKit.setManagedVisible(claimedNoticeLabel, true);
        } else {
            UiKit.setManagedVisible(claimBtn, false);
            UiKit.setManagedVisible(rejectBtn, false);
            UiKit.setManagedVisible(rejectForm, false);
            claimedNoticeLabel.getStyleClass().remove("notice-label");
            claimedNoticeLabel.getStyleClass().add("muted-label");
            claimedNoticeLabel.setText("Đơn này đã bị hủy / từ chối");
            UiKit.setManagedVisible(claimedNoticeLabel, true);
        }
    }

    @FXML
    private void handleClaim() {
        StaffBookingView v = selected();
        if (v == null || !v.claimable()) return;
        if (!UiKit.confirm(UiKit.windowOf(table), "Bạn muốn nhận đơn #" + v.booking().getId() + " về xử lý?")) return;
        try {
            Long orderId = facade.claimIncomingBooking(v.booking().getId(), emailSupplier.get());
            rejectReasonField.clear();
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã nhận đơn thành công. Chuyển sang mục 'Đơn đã nhận' để báo giá và xử lý.");
            if (onOrderClaimed != null) {
                onOrderClaimed.accept(orderId);
            }
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
            refreshData();
        }
    }

    @FXML
    private void handleReject() {
        StaffBookingView v = selected();
        if (v == null || !isAdmin || !v.claimable()) return;
        try {
            String note = rejectReasonField.getText();
            if (note == null || note.isBlank()) {
                UiKit.showError(UiKit.windowOf(table), "Vui lòng nhập lý do từ chối yêu cầu.");
                return;
            }
            if (!UiKit.confirm(UiKit.windowOf(table), "Từ chối đơn #" + v.booking().getId() + "?")) return;
            facade.rejectIncomingByAdmin(v.booking().getId(), emailSupplier.get(), note);
            rejectReasonField.clear();
            refreshData();
            UiKit.showInfo(UiKit.windowOf(table), "Đã từ chối đơn đặt lịch.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(table), ex.getMessage());
        }
    }
}
