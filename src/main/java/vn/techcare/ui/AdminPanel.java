package vn.techcare.ui;

import vn.techcare.catalog.CatalogForm;
import vn.techcare.catalog.Service;
import vn.techcare.ui.TechCareFacade.AdminStats;
import vn.techcare.user.AdminUserEditForm;
import vn.techcare.user.AdminUserForm;
import vn.techcare.user.Role;
import vn.techcare.user.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class AdminPanel extends JPanel implements Refreshable {

    private final TechCareFacade facade;
    private final Supplier<String> emailSupplier;

    // KPI labels
    private final JLabel userCountValue = kpiValue();
    private final JLabel serviceCountValue = kpiValue();
    private final JLabel pendingBookingValue = kpiValue();
    private final JLabel activeRepairValue = kpiValue();
    private final JLabel paidRevenueValue = kpiValue();

    // Service Catalog Management
    private final AdminServiceTableModel serviceModel = new AdminServiceTableModel();
    private final JTable serviceTable = UiKit.styledTable(serviceModel);
    private Long editingServiceId;
    private final JLabel serviceFormTitle = new JLabel("Thêm dịch vụ mới");
    private final JTextField serviceNameField = UiKit.textField(20);
    private final JTextField servicePriceField = UiKit.textField(20);
    private final JTextArea serviceDescArea = UiKit.textArea(4, true);
    private final JButton toggleServiceBtn;

    // Orders history
    private final AdminOrdersPanel adminOrdersPanel;

    // User Management
    private final AdminUserTableModel userModel = new AdminUserTableModel();
    private final JTable userTable = UiKit.styledTable(userModel);
    private Long editingUserId;
    private final JLabel userEditTitle = new JLabel("Chọn tài khoản để chỉnh sửa");
    private final JComboBox<Role> editRoleCombo = new JComboBox<>(new Role[]{Role.CUSTOMER, Role.STAFF});
    private final JCheckBox editActiveCheck = new JCheckBox("Tài khoản đang hoạt động");
    private final JButton saveUserEditBtn;

    public AdminPanel(TechCareFacade facade, Supplier<String> emailSupplier) {
        super(new BorderLayout());
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.adminOrdersPanel = new AdminOrdersPanel(facade, emailSupplier, this::refreshData);
        setBackground(UiKit.BG);

        JTabbedPane subTabs = new JTabbedPane();
        subTabs.setBackground(UiKit.BG);

        // --- Sub-tab 1: Dashboard KPIs ---
        JPanel dashboard = new JPanel(new BorderLayout(16, 16));
        dashboard.setBackground(UiKit.BG);
        dashboard.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel kpiGrid = new JPanel(new GridLayout(2, 3, 16, 16));
        kpiGrid.setOpaque(false);
        kpiGrid.add(kpiCard("Tổng số tài khoản", userCountValue));
        kpiGrid.add(kpiCard("Dịch vụ đang hiển thị", serviceCountValue));
        kpiGrid.add(kpiCard("Đơn mới chờ nhận", pendingBookingValue));
        kpiGrid.add(kpiCard("Phiếu đang sửa chữa", activeRepairValue));
        kpiGrid.add(kpiCard("Tổng doanh thu đã thu", paidRevenueValue));
        dashboard.add(kpiGrid, BorderLayout.NORTH);
        subTabs.addTab("Tổng quan hệ thống", dashboard);
        subTabs.addTab("Phiếu sửa chữa", adminOrdersPanel);

        // --- Sub-tab 2: Services management ---
        JPanel servicesPane = new JPanel(new BorderLayout(12, 12));
        servicesPane.setBackground(UiKit.BG);
        servicesPane.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JScrollPane svcScroll = new JScrollPane(serviceTable);
        svcScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel svcCard = UiKit.card(null);
        serviceFormTitle.setFont(UiKit.FONT_H2);
        serviceFormTitle.setForeground(UiKit.NAVY);
        svcCard.add(serviceFormTitle, BorderLayout.NORTH);

        JPanel priceRow = new JPanel(new BorderLayout(8, 0));
        priceRow.setOpaque(false);
        priceRow.add(servicePriceField, BorderLayout.CENTER);
        priceRow.add(UiKit.secondaryButton("Đặt 'Liên hệ'", () -> servicePriceField.setText("Liên hệ")), BorderLayout.EAST);

        JPanel svcForm = new JPanel(new GridBagLayout());
        svcForm.setOpaque(false);
        UiKit.addFormRow(svcForm, 0, "Tên dịch vụ *", serviceNameField);
        UiKit.addFormRow(svcForm, 1, "Giá (VND hoặc 'Liên hệ') *", priceRow);
        UiKit.addFormRow(svcForm, 2, "Mô tả", UiKit.scrollArea(serviceDescArea));
        JPanel svcWrap = new JPanel(new BorderLayout());
        svcWrap.setOpaque(false);
        svcWrap.add(svcForm, BorderLayout.NORTH);
        svcCard.add(svcWrap, BorderLayout.CENTER);

        JPanel svcBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        svcBtns.setOpaque(false);
        svcBtns.add(UiKit.secondaryButton("Nhập mới", this::clearServiceForm));
        toggleServiceBtn = UiKit.dangerButton("Ngừng hiển thị", this::handleToggleService);
        toggleServiceBtn.setEnabled(false);
        svcBtns.add(toggleServiceBtn);
        svcBtns.add(UiKit.primaryButton("Lưu dịch vụ", this::handleSaveService));
        svcCard.add(svcBtns, BorderLayout.SOUTH);

        JSplitPane svcSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, svcScroll, svcCard);
        svcSplit.setResizeWeight(0.58);
        svcSplit.setBorder(null);
        servicesPane.add(svcSplit, BorderLayout.CENTER);
        subTabs.addTab("Quản lý dịch vụ", servicesPane);

        serviceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = serviceTable.getSelectedRow();
                if (row >= 0) {
                    Service s = serviceModel.getAt(row);
                    editingServiceId = s.getId();
                    serviceFormTitle.setText("Cập nhật dịch vụ #" + s.getId());
                    serviceNameField.setText(s.getName());
                    servicePriceField.setText(s.getBasePrice() != null && s.getBasePrice().signum() == 0
                            ? "Liên hệ"
                            : s.getBasePrice().toPlainString());
                    serviceDescArea.setText(s.getDescription() != null ? s.getDescription() : "");
                    toggleServiceBtn.setEnabled(true);
                    toggleServiceBtn.setText(s.isActive() ? "Ngừng hiển thị" : "Hiển thị lại");
                }
            }
        });

        // --- Sub-tab 3: Users management ---
        JPanel usersPane = new JPanel(new BorderLayout(12, 12));
        usersPane.setBackground(UiKit.BG);
        usersPane.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel userTop = new JPanel(new BorderLayout());
        userTop.setOpaque(false);
        JLabel uTitle = new JLabel("Danh sách tài khoản người dùng");
        uTitle.setFont(UiKit.FONT_H2);
        uTitle.setForeground(UiKit.NAVY);
        userTop.add(uTitle, BorderLayout.WEST);
        userTop.add(UiKit.primaryButton("+ Tạo tài khoản mới (STAFF / CUSTOMER)", this::openCreateUserDialog), BorderLayout.EAST);
        usersPane.add(userTop, BorderLayout.NORTH);

        JScrollPane userScroll = new JScrollPane(userTable);
        userScroll.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));

        JPanel userEditCard = UiKit.card(null);
        userEditTitle.setFont(UiKit.FONT_H2);
        userEditTitle.setForeground(UiKit.NAVY);
        userEditCard.add(userEditTitle, BorderLayout.NORTH);

        UiKit.applyComboRenderer(editRoleCombo, "-- Chọn vai trò --", Role::label);
        editActiveCheck.setOpaque(false);
        JPanel uEditForm = new JPanel(new GridBagLayout());
        uEditForm.setOpaque(false);
        UiKit.addFormRow(uEditForm, 0, "Vai trò", editRoleCombo);
        UiKit.addFormRow(uEditForm, 1, "Trạng thái", editActiveCheck);
        JPanel uWrap = new JPanel(new BorderLayout());
        uWrap.setOpaque(false);
        uWrap.add(uEditForm, BorderLayout.NORTH);
        userEditCard.add(uWrap, BorderLayout.CENTER);

        saveUserEditBtn = UiKit.primaryButton("Cập nhật tài khoản", this::handleUpdateUser);
        saveUserEditBtn.setEnabled(false);
        JPanel uBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        uBtns.setOpaque(false);
        uBtns.add(saveUserEditBtn);
        userEditCard.add(uBtns, BorderLayout.SOUTH);

        JSplitPane userSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, userScroll, userEditCard);
        userSplit.setResizeWeight(0.65);
        userSplit.setBorder(null);
        usersPane.add(userSplit, BorderLayout.CENTER);
        subTabs.addTab("Quản lý tài khoản", usersPane);

        userTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = userTable.getSelectedRow();
                if (row >= 0) {
                    User u = userModel.getAt(row);
                    if (u.getRole() == Role.ADMIN) {
                        editingUserId = null;
                        userEditTitle.setText("Tài khoản ADMIN #" + u.getId() + " (không chỉnh sửa tại đây)");
                        editRoleCombo.setEnabled(false);
                        editActiveCheck.setEnabled(false);
                        saveUserEditBtn.setEnabled(false);
                    } else {
                        editingUserId = u.getId();
                        userEditTitle.setText("Chỉnh sửa: " + u.getFullName() + " (#" + u.getId() + ")");
                        editRoleCombo.setSelectedItem(u.getRole());
                        editActiveCheck.setSelected(u.isActive());
                        editRoleCombo.setEnabled(true);
                        editActiveCheck.setEnabled(true);
                        saveUserEditBtn.setEnabled(true);
                    }
                }
            }
        });

        add(subTabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        AdminStats stats = facade.adminStats();
        userCountValue.setText(String.valueOf(stats.userCount()));
        serviceCountValue.setText(String.valueOf(stats.activeServiceCount()));
        pendingBookingValue.setText(String.valueOf(stats.pendingBookings()));
        activeRepairValue.setText(String.valueOf(stats.activeRepairs()));
        paidRevenueValue.setText(UiKit.formatMoney(stats.paidTotal()));

        serviceModel.setRows(facade.allServices());
        clearServiceForm();

        userModel.setRows(facade.allUsers());
        editingUserId = null;
        userEditTitle.setText("Chọn tài khoản để chỉnh sửa");
        saveUserEditBtn.setEnabled(false);

        adminOrdersPanel.refreshData();
    }

    private void clearServiceForm() {
        editingServiceId = null;
        serviceTable.clearSelection();
        serviceFormTitle.setText("Thêm dịch vụ mới");
        serviceNameField.setText("");
        servicePriceField.setText("");
        serviceDescArea.setText("");
        toggleServiceBtn.setEnabled(false);
        toggleServiceBtn.setText("Ngừng hiển thị");
    }

    private void handleSaveService() {
        try {
            CatalogForm form = new CatalogForm();
            form.setName(serviceNameField.getText());
            form.setBasePrice(UiKit.parseServicePrice(servicePriceField.getText()));
            form.setDescription(serviceDescArea.getText());
            if (editingServiceId == null) {
                facade.createService(form);
                UiKit.showInfo(this, "Đã tạo dịch vụ mới.");
            } else {
                facade.updateService(editingServiceId, form);
                UiKit.showInfo(this, "Đã cập nhật dịch vụ.");
            }
            refreshData();
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handleToggleService() {
        int row = serviceTable.getSelectedRow();
        if (row < 0) return;
        Service s = serviceModel.getAt(row);
        boolean targetActive = !s.isActive();
        String verb = targetActive ? "hiển thị lại" : "ngừng hiển thị";
        if (!UiKit.confirm(this, "Bạn muốn " + verb + " dịch vụ '" + s.getName() + "'?")) return;
        try {
            facade.setServiceActive(s.getId(), targetActive);
            refreshData();
            UiKit.showInfo(this, "Đã cập nhật trạng thái dịch vụ.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void openCreateUserDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Tạo tài khoản mới (ADMIN)", true);
        JPanel content = UiKit.card("Thông tin tài khoản");

        JTextField fullName = UiKit.textField(22);
        JTextField email = UiKit.textField(22);
        JTextField phone = UiKit.textField(22);
        JPasswordField password = new JPasswordField(22);
        password.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.LINE, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        JComboBox<Role> roleCombo = new JComboBox<>(new Role[]{Role.STAFF, Role.CUSTOMER});
        UiKit.applyComboRenderer(roleCombo, "-- Chọn vai trò --", Role::label);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        UiKit.addFormRow(form, 0, "Họ và tên *", fullName);
        UiKit.addFormRow(form, 1, "Email *", email);
        UiKit.addFormRow(form, 2, "Số điện thoại", phone);
        UiKit.addFormRow(form, 3, "Mật khẩu (tối thiểu 8 ký tự) *", password);
        UiKit.addFormRow(form, 4, "Vai trò *", roleCombo);
        content.add(form, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.add(UiKit.secondaryButton("Hủy", dialog::dispose));
        btns.add(UiKit.primaryButton("Tạo tài khoản", () -> {
            try {
                AdminUserForm uForm = new AdminUserForm();
                uForm.setFullName(fullName.getText());
                uForm.setEmail(email.getText());
                uForm.setPhone(phone.getText());
                uForm.setPassword(new String(password.getPassword()));
                uForm.setRole((Role) roleCombo.getSelectedItem());
                facade.createUserByAdmin(emailSupplier.get(), uForm);
                dialog.dispose();
                refreshData();
                UiKit.showInfo(this, "Đã tạo tài khoản thành công.");
            } catch (IllegalArgumentException ex) {
                UiKit.showError(dialog, ex.getMessage());
            }
        }));
        content.add(btns, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.setSize(500, 360);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void handleUpdateUser() {
        if (editingUserId == null) return;
        try {
            AdminUserEditForm form = new AdminUserEditForm();
            form.setRole((Role) editRoleCombo.getSelectedItem());
            form.setActive(editActiveCheck.isSelected());
            facade.updateUserByAdmin(editingUserId, emailSupplier.get(), form);
            refreshData();
            UiKit.showInfo(this, "Đã cập nhật vai trò và trạng thái tài khoản.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private static JLabel kpiValue() {
        JLabel l = new JLabel("0");
        l.setFont(UiKit.FONT_H1);
        l.setForeground(UiKit.BLUE);
        return l;
    }

    private static JPanel kpiCard(String caption, JLabel valueLabel) {
        JPanel c = UiKit.card(null);
        JLabel cap = new JLabel(caption);
        cap.setForeground(UiKit.MUTED);
        cap.setFont(UiKit.FONT_BOLD);
        c.add(cap, BorderLayout.NORTH);
        c.add(valueLabel, BorderLayout.CENTER);
        return c;
    }

    private static class AdminServiceTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã", "Tên dịch vụ", "Giá cơ bản", "Trạng thái"};
        private List<Service> rows = new ArrayList<>();

        void setRows(List<Service> data) { this.rows = data; fireTableDataChanged(); }
        Service getAt(int row) { return rows.get(row); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Service s = rows.get(row);
            return switch (col) {
                case 0 -> "#" + s.getId();
                case 1 -> s.getName();
                case 2 -> UiKit.formatServicePrice(s.getBasePrice());
                case 3 -> s.isActive() ? "Đang hoạt động" : "Ngừng hiển thị";
                default -> "";
            };
        }
    }

    private static class AdminUserTableModel extends AbstractTableModel {
        private final String[] cols = {"Mã", "Họ và tên", "Email", "Điện thoại", "Vai trò", "Trạng thái"};
        private List<User> rows = new ArrayList<>();

        void setRows(List<User> data) { this.rows = data; fireTableDataChanged(); }
        User getAt(int row) { return rows.get(row); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            User u = rows.get(row);
            return switch (col) {
                case 0 -> "#" + u.getId();
                case 1 -> u.getFullName();
                case 2 -> u.getEmail();
                case 3 -> u.getPhone() != null ? u.getPhone() : "—";
                case 4 -> u.getRole().label();
                case 5 -> u.isActive() ? "Hoạt động" : "Đã khóa";
                default -> "";
            };
        }
    }
}
