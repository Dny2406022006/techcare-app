package vn.techcare.ui;

import vn.techcare.user.ChangePasswordForm;
import vn.techcare.user.ProfileForm;
import vn.techcare.user.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ProfilePanel extends JPanel implements Refreshable {

    private final TechCareFacade facade;
    private final Supplier<String> emailSupplier;
    private final Consumer<User> onProfileUpdated;

    private final JTextField emailField = UiKit.textField(22);
    private final JTextField roleField = UiKit.textField(22);
    private final JTextField fullNameField = UiKit.textField(22);
    private final JTextField phoneField = UiKit.textField(22);

    private final JPasswordField currentPasswordField = passwordField();
    private final JPasswordField newPasswordField = passwordField();
    private final JPasswordField confirmPasswordField = passwordField();

    public ProfilePanel(TechCareFacade facade, Supplier<String> emailSupplier, Consumer<User> onProfileUpdated) {
        super(new BorderLayout());
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.onProfileUpdated = onProfileUpdated;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        emailField.setEditable(false);
        emailField.setBackground(UiKit.BG);
        roleField.setEditable(false);
        roleField.setBackground(UiKit.BG);

        JPanel grid = new JPanel(new GridLayout(1, 2, 20, 20));
        grid.setOpaque(false);
        grid.add(buildInfoCard());
        grid.add(buildPasswordCard());

        JPanel topWrap = new JPanel(new BorderLayout());
        topWrap.setOpaque(false);
        topWrap.add(grid, BorderLayout.NORTH);
        add(topWrap, BorderLayout.CENTER);
    }

    private JPanel buildInfoCard() {
        JPanel card = UiKit.card("Thông tin tài khoản cá nhân");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        UiKit.addFormRow(form, 0, "Email đăng nhập", emailField);
        UiKit.addFormRow(form, 1, "Vai trò", roleField);
        UiKit.addFormRow(form, 2, "Họ và tên *", fullNameField);
        UiKit.addFormRow(form, 3, "Số điện thoại", phoneField);
        card.add(form, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton saveBtn = UiKit.primaryButton("Lưu thông tin", this::handleSaveProfile);
        btns.add(saveBtn);
        card.add(btns, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPasswordCard() {
        JPanel card = UiKit.card("Đổi mật khẩu đăng nhập");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        UiKit.addFormRow(form, 0, "Mật khẩu hiện tại *", currentPasswordField);
        UiKit.addFormRow(form, 1, "Mật khẩu mới (8–72 ký tự) *", newPasswordField);
        UiKit.addFormRow(form, 2, "Nhập lại mật khẩu mới *", confirmPasswordField);
        card.add(form, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton changePwdBtn = UiKit.primaryButton("Cập nhật mật khẩu", this::handleChangePassword);
        btns.add(changePwdBtn);
        card.add(btns, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void refreshData() {
        String email = emailSupplier.get();
        if (email == null) return;
        User user = facade.profile(email);
        emailField.setText(user.getEmail());
        roleField.setText(user.getRole().label());
        fullNameField.setText(user.getFullName());
        phoneField.setText(user.getPhone() != null ? user.getPhone() : "");
        clearPasswordFields();
    }

    private void handleSaveProfile() {
        try {
            String email = emailSupplier.get();
            ProfileForm form = new ProfileForm();
            form.setFullName(fullNameField.getText());
            form.setPhone(phoneField.getText());
            facade.updateProfile(email, form);
            User updated = facade.profile(email);
            onProfileUpdated.accept(updated);
            UiKit.showInfo(this, "Đã cập nhật hồ sơ cá nhân.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handleChangePassword() {
        try {
            ChangePasswordForm form = new ChangePasswordForm();
            form.setCurrentPassword(new String(currentPasswordField.getPassword()));
            form.setNewPassword(new String(newPasswordField.getPassword()));
            form.setConfirmPassword(new String(confirmPasswordField.getPassword()));
            facade.changePassword(emailSupplier.get(), form);
            clearPasswordFields();
            UiKit.showInfo(this, "Đã đổi mật khẩu thành công.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void clearPasswordFields() {
        currentPasswordField.setText("");
        newPasswordField.setText("");
        confirmPasswordField.setText("");
    }

    private static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField(22);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.LINE, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        return field;
    }
}
