package vn.techcare.ui;

import vn.techcare.user.RegistrationForm;
import vn.techcare.user.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.function.Consumer;

public class GuestAuthPanel extends JPanel {

    public static final String CARD_LOGIN = "LOGIN";
    public static final String CARD_REGISTER = "REGISTER";

    private final TechCareFacade facade;
    private final Consumer<User> onAuthenticated;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardContainer = new JPanel(cards);

    private final JTextField loginEmail = UiKit.textField(24);
    private final JPasswordField loginPassword = passwordField();

    private final JTextField regFullName = UiKit.textField(24);
    private final JTextField regEmail = UiKit.textField(24);
    private final JTextField regPhone = UiKit.textField(24);
    private final JPasswordField regPassword = passwordField();

    public GuestAuthPanel(TechCareFacade facade, Consumer<User> onAuthenticated) {
        super(new GridBagLayout());
        this.facade = facade;
        this.onAuthenticated = onAuthenticated;
        setBackground(UiKit.BG);

        cardContainer.setOpaque(false);
        cardContainer.setPreferredSize(new Dimension(480, 380));
        cardContainer.add(buildLoginCard(), CARD_LOGIN);
        cardContainer.add(buildRegisterCard(), CARD_REGISTER);
        add(cardContainer);
    }

    public void showCard(String cardName) {
        cards.show(cardContainer, cardName);
    }

    private JPanel buildLoginCard() {
        JPanel card = UiKit.card("Đăng nhập hệ thống TechCare");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        UiKit.addFormRow(form, 0, "Email", loginEmail);
        UiKit.addFormRow(form, 1, "Mật khẩu", loginPassword);
        card.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton toReg = UiKit.secondaryButton("Chưa có tài khoản? Đăng ký", () -> showCard(CARD_REGISTER));
        JButton submit = UiKit.primaryButton("Đăng nhập", this::handleLogin);
        loginPassword.addActionListener(e -> handleLogin());
        buttons.add(toReg);
        buttons.add(submit);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRegisterCard() {
        JPanel card = UiKit.card("Đăng ký tài khoản khách hàng");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        UiKit.addFormRow(form, 0, "Họ và tên *", regFullName);
        UiKit.addFormRow(form, 1, "Email *", regEmail);
        UiKit.addFormRow(form, 2, "Số điện thoại", regPhone);
        UiKit.addFormRow(form, 3, "Mật khẩu (tối thiểu 8 ký tự) *", regPassword);
        card.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton toLogin = UiKit.secondaryButton("Quay lại Đăng nhập", () -> showCard(CARD_LOGIN));
        JButton submit = UiKit.primaryButton("Tạo tài khoản", this::handleRegister);
        buttons.add(toLogin);
        buttons.add(submit);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private void handleLogin() {
        try {
            String email = loginEmail.getText();
            String password = new String(loginPassword.getPassword());
            User user = facade.login(email, password);
            loginPassword.setText("");
            onAuthenticated.accept(user);
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private void handleRegister() {
        try {
            RegistrationForm form = new RegistrationForm();
            form.setFullName(regFullName.getText());
            form.setEmail(regEmail.getText());
            form.setPhone(regPhone.getText());
            form.setPassword(new String(regPassword.getPassword()));
            facade.registerCustomer(form);

            String registeredEmail = regEmail.getText().trim();
            regFullName.setText("");
            regEmail.setText("");
            regPhone.setText("");
            regPassword.setText("");
            loginEmail.setText(registeredEmail);
            showCard(CARD_LOGIN);
            UiKit.showInfo(this, "Đăng ký tài khoản thành công. Hãy nhập mật khẩu để đăng nhập.");
        } catch (IllegalArgumentException ex) {
            UiKit.showError(this, ex.getMessage());
        }
    }

    private static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField(24);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.LINE, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        return field;
    }
}
