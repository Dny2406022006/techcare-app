package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import vn.techcare.user.AdminUserForm;
import vn.techcare.user.Role;

public class AdminCreateUserDialogController {

    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<Role> roleCombo;

    private TechCareFacade facade;
    private String adminEmail;
    private Stage stage;
    private Runnable onCreated;

    @FXML
    private void initialize() {
        roleCombo.getItems().addAll(Role.STAFF, Role.CUSTOMER);
        UiKit.setupCombo(roleCombo, "-- Chọn vai trò --", Role::label);
        roleCombo.getSelectionModel().selectFirst();
    }

    public void initData(TechCareFacade facade, String adminEmail, Stage stage, Runnable onCreated) {
        this.facade = facade;
        this.adminEmail = adminEmail;
        this.stage = stage;
        this.onCreated = onCreated;
    }

    @FXML
    private void handleCancel() {
        stage.close();
    }

    @FXML
    private void handleCreate() {
        try {
            AdminUserForm form = new AdminUserForm();
            form.setFullName(fullNameField.getText());
            form.setEmail(emailField.getText());
            form.setPhone(phoneField.getText());
            form.setPassword(passwordField.getText());
            form.setRole(roleCombo.getValue());
            facade.createUserByAdmin(adminEmail, form);
            stage.close();
            if (onCreated != null) {
                onCreated.run();
            }
        } catch (IllegalArgumentException ex) {
            UiKit.showError(stage, ex.getMessage());
        }
    }
}
