package vn.techcare.ui;

import vn.techcare.user.Role;
import vn.techcare.user.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

public class TechCareFrame extends JFrame {

    private static final String MODE_GUEST_CATALOG = "GUEST_CATALOG";
    private static final String MODE_GUEST_AUTH = "GUEST_AUTH";
    private static final String MODE_APP = "APP";

    private final TechCareFacade facade;
    private User currentUser;

    private final JLabel sessionLabel = new JLabel();
    private final JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    private final CardLayout rootCards = new CardLayout();
    private final JPanel rootBody = new JPanel(rootCards);

    private final CatalogPanel guestCatalogPanel;
    private final GuestAuthPanel guestAuthPanel;
    private final JTabbedPane appTabs = new JTabbedPane();

    public TechCareFrame(TechCareFacade facade) {
        super("TechCare — Hệ thống Quản lý Sửa chữa Máy tính");
        this.facade = facade;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 650));
        setSize(1240, 780);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiKit.BG);
        root.add(buildHeader(), BorderLayout.NORTH);

        guestCatalogPanel = new CatalogPanel(facade, "Đăng nhập để đặt lịch sửa chữa", s -> openGuestAuth(GuestAuthPanel.CARD_LOGIN));
        guestAuthPanel = new GuestAuthPanel(facade, this::onLoginSuccess);

        rootBody.setBackground(UiKit.BG);
        rootBody.add(guestCatalogPanel, MODE_GUEST_CATALOG);
        rootBody.add(guestAuthPanel, MODE_GUEST_AUTH);
        rootBody.add(appTabs, MODE_APP);
        root.add(rootBody, BorderLayout.CENTER);

        appTabs.addChangeListener(e -> refreshCurrentTab());

        setContentPane(root);
        enterGuestMode();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UiKit.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.LINE),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)
        ));

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandBox.setOpaque(false);
        JLabel brand = new JLabel("TECHCARE");
        brand.setFont(UiKit.FONT_H1);
        brand.setForeground(UiKit.BLUE);
        sessionLabel.setFont(UiKit.FONT_BODY);
        sessionLabel.setForeground(UiKit.MUTED);
        brandBox.add(brand);
        brandBox.add(sessionLabel);
        header.add(brandBox, BorderLayout.WEST);

        headerActions.setOpaque(false);
        header.add(headerActions, BorderLayout.EAST);
        return header;
    }

    private void enterGuestMode() {
        currentUser = null;
        sessionLabel.setText("| Chăm sóc thiết bị, an tâm mỗi ngày");
        headerActions.removeAll();
        headerActions.add(UiKit.secondaryButton("Xem dịch vụ", () -> {
            guestCatalogPanel.refreshData();
            rootCards.show(rootBody, MODE_GUEST_CATALOG);
        }));
        headerActions.add(UiKit.secondaryButton("Đăng ký", () -> openGuestAuth(GuestAuthPanel.CARD_REGISTER)));
        headerActions.add(UiKit.primaryButton("Đăng nhập", () -> openGuestAuth(GuestAuthPanel.CARD_LOGIN)));
        headerActions.revalidate();
        headerActions.repaint();

        guestCatalogPanel.refreshData();
        rootCards.show(rootBody, MODE_GUEST_CATALOG);
    }

    private void openGuestAuth(String card) {
        guestAuthPanel.showCard(card);
        rootCards.show(rootBody, MODE_GUEST_AUTH);
    }

    private void onLoginSuccess(User user) {
        this.currentUser = user;
        updateUserHeader(user);

        headerActions.removeAll();
        JButton refreshBtn = UiKit.secondaryButton("Làm mới dữ liệu", this::refreshCurrentTab);
        JButton logoutBtn = UiKit.dangerButton("Đăng xuất", () -> {
            if (UiKit.confirm(this, "Bạn muốn đăng xuất khỏi tài khoản " + currentUser.getEmail() + "?")) {
                appTabs.removeAll();
                enterGuestMode();
            }
        });
        headerActions.add(refreshBtn);
        headerActions.add(logoutBtn);
        headerActions.revalidate();
        headerActions.repaint();

        rebuildTabsForRole(user.getRole());
        rootCards.show(rootBody, MODE_APP);
        refreshCurrentTab();
    }

    private void updateUserHeader(User user) {
        this.currentUser = user;
        sessionLabel.setText("| Xin chào, " + user.getFullName() + " (" + user.getRole().label() + ")");
    }

    private void rebuildTabsForRole(Role role) {
        appTabs.removeAll();

        CustomerBookingsPanel bookingsPanel = new CustomerBookingsPanel(facade, this::currentEmail);
        CatalogPanel catalogPanel = new CatalogPanel(facade, "Đặt lịch dịch vụ đang chọn", selected -> {
            appTabs.setSelectedComponent(bookingsPanel);
            bookingsPanel.openBookingDialog(null, selected != null ? selected.getId() : null);
        });
        ProfilePanel profilePanel = new ProfilePanel(facade, this::currentEmail, this::updateUserHeader);

        if (role == Role.ADMIN) {
            appTabs.addTab("Quản trị hệ thống", new AdminPanel(facade, this::currentEmail));
        }
        if (role == Role.STAFF || role == Role.ADMIN) {
            final int workspaceTabIndex = appTabs.getTabCount();
            StaffWorkspacePanel workspacePanel = new StaffWorkspacePanel(
                    facade,
                    this::currentEmail,
                    role == Role.ADMIN,
                    count -> appTabs.setTitleAt(workspaceTabIndex,
                            count > 0 ? "Tiếp nhận và quản lý đơn (" + count + ")" : "Tiếp nhận và quản lý đơn")
            );
            int initialCount = facade.unclaimedIncomingCount();
            appTabs.addTab(
                    initialCount > 0 ? "Tiếp nhận và quản lý đơn (" + initialCount + ")" : "Tiếp nhận và quản lý đơn",
                    workspacePanel
            );
        }

        appTabs.addTab("Dịch vụ", catalogPanel);
        appTabs.addTab("Đặt và theo dõi lịch", bookingsPanel);
        appTabs.addTab("Hồ sơ cá nhân", profilePanel);

        appTabs.setSelectedIndex(0);
    }

    private String currentEmail() {
        return currentUser != null ? currentUser.getEmail() : null;
    }

    private void refreshCurrentTab() {
        Component selected = appTabs.getSelectedComponent();
        if (selected instanceof Refreshable refreshable) {
            try {
                refreshable.refreshData();
            } catch (Exception ex) {
                UiKit.showError(this, "Không thể tải dữ liệu: " + ex.getMessage());
            }
        }
    }
}
