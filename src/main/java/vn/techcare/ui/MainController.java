package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import vn.techcare.user.Role;
import vn.techcare.user.User;

public class MainController {

    @FXML private Label sessionLabel;
    @FXML private HBox headerActions;
    @FXML private StackPane rootBody;
    @FXML private StackPane guestCatalogSlot;
    @FXML private StackPane guestAuthSlot;
    @FXML private TabPane appTabs;

    private TechCareFacade facade;
    private User currentUser;
    private CatalogController guestCatalogController;
    private GuestAuthController guestAuthController;

    @FXML
    private void initialize() {
        appTabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> refreshTab(newTab));
    }

    public void initData(TechCareFacade facade) {
        this.facade = facade;

        UiKit.LoadedView<CatalogController> catalogView = UiKit.loadFxml("/fxml/CatalogView.fxml");
        guestCatalogController = catalogView.controller();
        guestCatalogController.initData(facade, "Đăng nhập để đặt lịch sửa chữa",
                selected -> openGuestAuth(GuestAuthController.MODE_LOGIN));
        guestCatalogSlot.getChildren().setAll(catalogView.root());

        UiKit.LoadedView<GuestAuthController> authView = UiKit.loadFxml("/fxml/GuestAuthView.fxml");
        guestAuthController = authView.controller();
        guestAuthController.initData(facade, this::onLoginSuccess);
        guestAuthSlot.getChildren().setAll(authView.root());

        enterGuestMode();
    }

    private void showBody(Node active) {
        for (Node child : rootBody.getChildren()) {
            UiKit.setManagedVisible(child, child == active);
        }
    }

    private void enterGuestMode() {
        currentUser = null;
        sessionLabel.setText("| Chăm sóc thiết bị, an tâm mỗi ngày");
        headerActions.getChildren().setAll(
                UiKit.styledButton("Xem dịch vụ", "btn-secondary", () -> {
                    guestCatalogController.refreshData();
                    showBody(guestCatalogSlot);
                }),
                UiKit.styledButton("Đăng ký", "btn-secondary", () -> openGuestAuth(GuestAuthController.MODE_REGISTER)),
                UiKit.styledButton("Đăng nhập", "btn-primary", () -> openGuestAuth(GuestAuthController.MODE_LOGIN))
        );
        guestCatalogController.refreshData();
        showBody(guestCatalogSlot);
    }

    private void openGuestAuth(String mode) {
        guestAuthController.showCard(mode);
        showBody(guestAuthSlot);
    }

    private void onLoginSuccess(User user) {
        updateUserHeader(user);

        Button refreshBtn = UiKit.styledButton("Làm mới dữ liệu", "btn-secondary",
                () -> refreshTab(appTabs.getSelectionModel().getSelectedItem()));
        Button logoutBtn = UiKit.styledButton("Đăng xuất", "btn-danger", () -> {
            if (UiKit.confirm(UiKit.windowOf(rootBody),
                    "Bạn muốn đăng xuất khỏi tài khoản " + currentUser.getEmail() + "?")) {
                appTabs.getTabs().clear();
                enterGuestMode();
            }
        });
        headerActions.getChildren().setAll(refreshBtn, logoutBtn);

        rebuildTabsForRole(user.getRole());
        showBody(appTabs);
        refreshTab(appTabs.getSelectionModel().getSelectedItem());
    }

    private void updateUserHeader(User user) {
        this.currentUser = user;
        sessionLabel.setText("| Xin chào, " + user.getFullName() + " (" + user.getRole().label() + ")");
    }

    private void rebuildTabsForRole(Role role) {
        appTabs.getTabs().clear();

        UiKit.LoadedView<CustomerBookingsController> bookingsView = UiKit.loadFxml("/fxml/CustomerBookingsView.fxml");
        bookingsView.controller().initData(facade, this::currentEmail);
        Tab bookingsTab = createTab("Đặt và theo dõi lịch", bookingsView.root(), bookingsView.controller());

        UiKit.LoadedView<CatalogController> catalogView = UiKit.loadFxml("/fxml/CatalogView.fxml");
        catalogView.controller().initData(facade, "Đặt lịch dịch vụ đang chọn", selected -> {
            appTabs.getSelectionModel().select(bookingsTab);
            bookingsView.controller().openBookingDialog(null, selected != null ? selected.getId() : null);
        });
        Tab catalogTab = createTab("Dịch vụ", catalogView.root(), catalogView.controller());

        UiKit.LoadedView<ProfileController> profileView = UiKit.loadFxml("/fxml/ProfileView.fxml");
        profileView.controller().initData(facade, this::currentEmail, this::updateUserHeader);
        Tab profileTab = createTab("Hồ sơ cá nhân", profileView.root(), profileView.controller());

        if (role == Role.ADMIN) {
            UiKit.LoadedView<AdminController> adminView = UiKit.loadFxml("/fxml/AdminView.fxml");
            adminView.controller().initData(facade, this::currentEmail);
            appTabs.getTabs().add(createTab("Quản trị hệ thống", adminView.root(), adminView.controller()));
        }

        if (role == Role.STAFF || role == Role.ADMIN) {
            int initialCount = facade.unclaimedIncomingCount();
            UiKit.LoadedView<StaffWorkspaceController> workspaceView = UiKit.loadFxml("/fxml/StaffWorkspaceView.fxml");
            Tab workspaceTab = createTab(
                    formatWorkspaceTitle(initialCount),
                    workspaceView.root(),
                    workspaceView.controller()
            );
            workspaceView.controller().initData(
                    facade,
                    this::currentEmail,
                    role == Role.ADMIN,
                    count -> workspaceTab.setText(formatWorkspaceTitle(count))
            );
            appTabs.getTabs().add(workspaceTab);
        }

        appTabs.getTabs().addAll(catalogTab, bookingsTab, profileTab);
        appTabs.getSelectionModel().select(0);
    }

    private static String formatWorkspaceTitle(int count) {
        return count > 0 ? "Tiếp nhận và quản lý đơn (" + count + ")" : "Tiếp nhận và quản lý đơn";
    }

    private static Tab createTab(String title, Node content, Refreshable controller) {
        Tab tab = new Tab(title, content);
        tab.setUserData(controller);
        return tab;
    }

    private String currentEmail() {
        return currentUser != null ? currentUser.getEmail() : null;
    }

    private void refreshTab(Tab tab) {
        if (tab != null && tab.getUserData() instanceof Refreshable refreshable) {
            try {
                refreshable.refreshData();
            } catch (Exception ex) {
                UiKit.showError(UiKit.windowOf(rootBody), "Không thể tải dữ liệu: " + ex.getMessage());
            }
        }
    }
}
