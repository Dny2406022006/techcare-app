package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import vn.techcare.user.RegistrationForm;
import vn.techcare.user.User;

import java.util.function.Consumer;

public class GuestAuthController {

    public static final String MODE_LOGIN = "LOGIN";
    public static final String MODE_REGISTER = "REGISTER";

    @FXML private VBox loginCard;
    @FXML private TextField loginEmail;
    @FXML private PasswordField loginPassword;
    @FXML private VBox registerCard;
    @FXML private TextField regFullName;
    @FXML private TextField regEmail;
    @FXML private TextField regPhone;
    @FXML private PasswordField regPassword;

    private TechCareFacade facade;
    private Consumer<User> onAuthenticated;

    public void initData(TechCareFacade facade, Consumer<User> onAuthenticated) {
        this.facade = facade;
        this.onAuthenticated = onAuthenticated;
    }

    public void showCard(String mode) {
        boolean isLogin = MODE_LOGIN.equals(mode);
        UiKit.setManagedVisible(loginCard, isLogin);
        UiKit.setManagedVisible(registerCard, !isLogin);
    }

    @FXML
    private void showLogin() {
        showCard(MODE_LOGIN);
    }

    @FXML
    private void showRegister() {
        showCard(MODE_REGISTER);
    }

    @FXML
    private void handleLogin() {
        try {
            User user = facade.login(loginEmail.getText(), loginPassword.getText());
            loginPassword.clear();
            onAuthenticated.accept(user);
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(loginCard), ex.getMessage());
        }
    }

    @FXML
    private void handleRegister() {
        try {
            RegistrationForm form = new RegistrationForm();
            form.setFullName(regFullName.getText());
            form.setEmail(regEmail.getText());
            form.setPhone(regPhone.getText());
            form.setPassword(regPassword.getText());
            facade.registerCustomer(form);

            String registeredEmail = regEmail.getText().trim();
            regFullName.clear();
            regEmail.clear();
            regPhone.clear();
            regPassword.clear();
            loginEmail.setText(registeredEmail);
            showCard(MODE_LOGIN);
            UiKit.showInfo(UiKit.windowOf(registerCard), "Đăng ký tài khoản thành công. Hãy nhập mật khẩu để đăng nhập.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(UiKit.windowOf(registerCard), ex.getMessage());
        }
    }
}
