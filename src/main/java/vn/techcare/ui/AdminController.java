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
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import vn.techcare.catalog.CatalogForm;
import vn.techcare.catalog.Service;
import vn.techcare.ui.TechCareFacade.AdminStats;
import vn.techcare.user.AdminUserEditForm;
import vn.techcare.user.Role;
import vn.techcare.user.User;

import java.util.function.Supplier;

public class AdminController implements Refreshable {

    @FXML private Label userCountValue;
    @FXML private Label serviceCountValue;
    @FXML private Label pendingBookingValue;
    @FXML private Label activeRepairValue;
    @FXML private Label paidRevenueValue;

    @FXML private TableView<Service> serviceTable;
    @FXML private TableColumn<Service, String> svcIdCol;
    @FXML private TableColumn<Service, String> svcNameCol;
    @FXML private TableColumn<Service, String> svcPriceCol;
    @FXML private TableColumn<Service, String> svcStatusCol;
    @FXML private Label serviceFormTitle;
    @FXML private TextField serviceNameField;
    @FXML private TextField servicePriceField;
    @FXML private TextArea serviceDescArea;
    @FXML private Button toggleServiceBtn;

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, String> userIdCol;
    @FXML private TableColumn<User, String> userNameCol;
    @FXML private TableColumn<User, String> userEmailCol;
    @FXML private TableColumn<User, String> userPhoneCol;
    @FXML private TableColumn<User, String> userRoleCol;
    @FXML private TableColumn<User, String> userStatusCol;
    @FXML private Label userEditTitle;
    @FXML private ComboBox<Role> editRoleCombo;
    @FXML private CheckBox editActiveCheck;
    @FXML private Button deleteUserBtn;
    @FXML private Button saveUserEditBtn;

    @FXML private StackPane ordersTabSlot;

    private TechCareFacade facade;
    private Supplier<String> emailSupplier;
    private AdminOrdersController adminOrdersController;
    private Long editingServiceId;
    private Long editingUserId;

    @FXML
    private void initialize() {
        UiKit.setupColumn(svcIdCol, s -> "#" + s.getId());
        UiKit.setupColumn(svcNameCol, Service::getName);
        UiKit.setupColumn(svcPriceCol, s -> UiKit.formatServicePrice(s.getBasePrice()));
        UiKit.setupColumn(svcStatusCol, s -> s.isActive() ? "Đang hoạt động" : "Ngừng hiển thị");

        serviceTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, s) -> {
            if (s != null) {
                editingServiceId = s.getId();
                serviceFormTitle.setText("Cập nhật dịch vụ #" + s.getId());
                serviceNameField.setText(s.getName());
                servicePriceField.setText(s.getBasePrice() == null || s.getBasePrice().signum() == 0
                        ? "Liên hệ"
                        : s.getBasePrice().toPlainString());
                serviceDescArea.setText(s.getDescription() != null ? s.getDescription() : "");
                toggleServiceBtn.setDisable(false);
                toggleServiceBtn.setText(s.isActive() ? "Ngừng hiển thị" : "Hiển thị lại");
            }
        });

        UiKit.setupColumn(userIdCol, u -> "#" + u.getId());
        UiKit.setupColumn(userNameCol, User::getFullName);
        UiKit.setupColumn(userEmailCol, User::getEmail);
        UiKit.setupColumn(userPhoneCol, u -> u.getPhone() != null ? u.getPhone() : "—");
        UiKit.setupColumn(userRoleCol, u -> u.getRole().label());
        UiKit.setupColumn(userStatusCol, u -> u.isActive() ? "Hoạt động" : "Đã khóa");

        editRoleCombo.getItems().addAll(Role.CUSTOMER, Role.STAFF);
        UiKit.setupCombo(editRoleCombo, "-- Chọn vai trò --", Role::label);

        userTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, u) -> {
            if (u == null) return;
            if (u.getRole() == Role.ADMIN) {
                editingUserId = null;
                userEditTitle.setText("Tài khoản ADMIN #" + u.getId() + " (không chỉnh sửa tại đây)");
                editRoleCombo.setDisable(true);
                editActiveCheck.setDisable(true);
                saveUserEditBtn.setDisable(true);
                deleteUserBtn.setDisable(true);
            } else {
                editingUserId = u.getId();
                userEditTitle.setText("Chỉnh sửa: " + u.getFullName() + " (#" + u.getId() + ")");
                editRoleCombo.setValue(u.getRole());
                editActiveCheck.setSelected(u.isActive());
                editRoleCombo.setDisable(false);
                editActiveCheck.setDisable(false);
                saveUserEditBtn.setDisable(false);
                deleteUserBtn.setDisable(false);
            }
        });
    }

    public void initData(TechCareFacade facade, Supplier<String> emailSupplier) {
        this.facade = facade;
        this.emailSupplier = emailSupplier;

        UiKit.LoadedView<AdminOrdersController> ordersView = UiKit.loadFxml("/fxml/AdminOrdersView.fxml");
        adminOrdersController = ordersView.controller();
        adminOrdersController.initData(facade, emailSupplier, this::refreshData);
        ordersTabSlot.getChildren().setAll(ordersView.root());
    }

    @Override
    public void refreshData() {
        AdminStats stats = facade.adminStats();
        userCountValue.setText(String.valueOf(stats.userCount()));
        serviceCountValue.setText(String.valueOf(stats.activeServiceCount()));
        pendingBookingValue.setText(String.valueOf(stats.pendingBookings()));
        activeRepairValue.setText(String.valueOf(stats.activeRepairs()));
        paidRevenueValue.setText(UiKit.formatMoney(stats.paidTotal()));

        serviceTable.getItems().setAll(facade.allServices());
        clearServiceForm();

        userTable.getItems().setAll(facade.allUsers());
        editingUserId = null;
        userEditTitle.setText("Chọn tài khoản để chỉnh sửa");
        editRoleCombo.setDisable(true);
        editActiveCheck.setDisable(true);
        saveUserEditBtn.setDisable(true);
        deleteUserBtn.setDisable(true);

        adminOrdersController.refreshData();
    }

    @FXML
    private void handleContactPrice() {
        servicePriceField.setText("Liên hệ");
    }

    @FXML
    private void clearServiceForm() {
        editingServiceId = null;
        serviceTable.getSelectionModel().clearSelection();
        serviceFormTitle.setText("Thêm dịch vụ mới");
        serviceNameField.clear();
        servicePriceField.clear();
        serviceDescArea.clear();
        toggleServiceBtn.setDisable(true);
        toggleServiceBtn.setText("Ngừng hiển thị");
    }

    @FXML
    private void handleSaveService() {
        try {
            CatalogForm form = new CatalogForm();
            form.setName(serviceNameField.getText());
            form.setBasePrice(UiKit.parseServicePrice(servicePriceField.getText()));
            form.setDescription(serviceDescArea.getText());
            if (editingServiceId == null) {
                facade.createService(form);
                UiKit.showInfo(UiKit.windowOf(serviceTable), "Đã tạo dịch vụ mới.");
            } else {
                facade.updateService(editingServiceId, form);
                UiKit.showInfo(UiKit.windowOf(serviceTable), "Đã cập nhật dịch vụ.");
            }
            refreshData();
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(serviceTable), ex.getMessage());
        }
    }

    @FXML
    private void handleToggleService() {
        Service s = serviceTable.getSelectionModel().getSelectedItem();
        if (s == null) return;
        boolean targetActive = !s.isActive();
        String verb = targetActive ? "hiển thị lại" : "ngừng hiển thị";
        if (!UiKit.confirm(UiKit.windowOf(serviceTable), "Bạn muốn " + verb + " dịch vụ '" + s.getName() + "'?")) {
            return;
        }
        try {
            facade.setServiceActive(s.getId(), targetActive);
            refreshData();
            UiKit.showInfo(UiKit.windowOf(serviceTable), "Đã cập nhật trạng thái dịch vụ.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(serviceTable), ex.getMessage());
        }
    }

    @FXML
    private void handleCreateUser() {
        UiKit.LoadedView<AdminCreateUserDialogController> dialogView = UiKit.loadFxml("/fxml/AdminCreateUserDialog.fxml");
        Stage dialogStage = UiKit.createModalStage(
                UiKit.windowOf(userTable),
                "Tạo tài khoản mới (ADMIN)",
                dialogView.root(),
                500,
                360
        );
        dialogView.controller().initData(facade, emailSupplier.get(), dialogStage, () -> {
            refreshData();
            UiKit.showInfo(UiKit.windowOf(userTable), "Đã tạo tài khoản thành công.");
        });
        dialogStage.showAndWait();
    }

    @FXML
    private void handleUpdateUser() {
        if (editingUserId == null) return;
        try {
            AdminUserEditForm form = new AdminUserEditForm();
            form.setRole(editRoleCombo.getValue());
            form.setActive(editActiveCheck.isSelected());
            facade.updateUserByAdmin(editingUserId, emailSupplier.get(), form);
            refreshData();
            UiKit.showInfo(UiKit.windowOf(userTable), "Đã cập nhật vai trò và trạng thái tài khoản.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(userTable), ex.getMessage());
        }
    }

    @FXML
    private void handleDeleteUser() {
        if (editingUserId == null) return;
        if (!UiKit.confirm(UiKit.windowOf(userTable),
                "Bạn có chắc chắn muốn xoá tài khoản #" + editingUserId + "?\nHành động này không thể hoàn tác.")) {
            return;
        }
        try {
            facade.deleteUserByAdmin(editingUserId, emailSupplier.get());
            refreshData();
            UiKit.showInfo(UiKit.windowOf(userTable), "Đã xoá tài khoản.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(userTable), ex.getMessage());
        }
    }
}
