package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import vn.techcare.user.ChangePasswordForm;
import vn.techcare.user.ProfileForm;
import vn.techcare.user.User;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class ProfileController implements Refreshable {

    @FXML private TextField emailField;
    @FXML private TextField roleField;
    @FXML private TextField fullNameField;
    @FXML private TextField phoneField;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    private TechCareFacade facade;
    private Supplier<String> emailSupplier;
    private Consumer<User> onProfileUpdated;

    public void initData(TechCareFacade facade, Supplier<String> emailSupplier, Consumer<User> onProfileUpdated) {
        this.facade = facade;
        this.emailSupplier = emailSupplier;
        this.onProfileUpdated = onProfileUpdated;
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

    @FXML
    private void handleSaveProfile() {
        try {
            String email = emailSupplier.get();
            ProfileForm form = new ProfileForm();
            form.setFullName(fullNameField.getText());
            form.setPhone(phoneField.getText());
            facade.updateProfile(email, form);
            onProfileUpdated.accept(facade.profile(email));
            UiKit.showInfo(UiKit.windowOf(fullNameField), "Đã cập nhật hồ sơ cá nhân.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(fullNameField), ex.getMessage());
        }
    }

    @FXML
    private void handleChangePassword() {
        try {
            ChangePasswordForm form = new ChangePasswordForm();
            form.setCurrentPassword(currentPasswordField.getText());
            form.setNewPassword(newPasswordField.getText());
            form.setConfirmPassword(confirmPasswordField.getText());
            facade.changePassword(emailSupplier.get(), form);
            clearPasswordFields();
            UiKit.showInfo(UiKit.windowOf(currentPasswordField), "Đã đổi mật khẩu thành công.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(currentPasswordField), ex.getMessage());
        }
    }

    private void clearPasswordFields() {
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }
}
