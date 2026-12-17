package vn.techcare.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.List;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public User authenticate(String email, String rawPassword) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Hãy nhập đầy đủ email và mật khẩu.");
        }
        User user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("Email hoặc mật khẩu chưa đúng."));
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Email hoặc mật khẩu chưa đúng.");
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException("Tài khoản này đã bị vô hiệu hóa.");
        }
        return user;
    }

    @Transactional
    public void registerCustomer(RegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }

        users.save(new User(
                form.getFullName().trim(),
                email,
                passwordEncoder.encode(form.getPassword()),
                form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone().trim(),
                Role.CUSTOMER
        ));
    }

    public User profile(String email) {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
    }

    @Transactional
    public void updateProfile(String email, ProfileForm form) {
        User user = profile(email);
        String phone = form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone().trim();
        user.updateProfile(form.getFullName().trim(), phone);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordForm form) {
        User user = profile(email);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại chưa đúng.");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu nhập lại không khớp.");
        }
        if (passwordEncoder.matches(form.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        user.changePassword(passwordEncoder.encode(form.getNewPassword()));
    }

    public List<User> allUsers() { return users.findAllByOrderByCreatedAtDesc(); }

    public User get(Long userId) {
        return users.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
    }

    @Transactional
    public void createByAdmin(String actorEmail, AdminUserForm form) {
        requireAdmin(actorEmail);
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (form.getRole() != Role.CUSTOMER && form.getRole() != Role.STAFF) {
            throw new IllegalArgumentException("Chỉ được tạo tài khoản CUSTOMER hoặc STAFF.");
        }
        if (users.existsByEmail(email)) throw new EmailAlreadyUsedException();
        users.save(new User(form.getFullName().trim(), email, passwordEncoder.encode(form.getPassword()),
                form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone().trim(), form.getRole()));
    }

    @Transactional
    public void deactivateByAdmin(Long userId, String actorEmail) {
        User actor = requireAdmin(actorEmail);
        User target = get(userId);
        if (actor.getId().equals(target.getId())) throw new IllegalArgumentException("Không thể tự vô hiệu hóa tài khoản đang đăng nhập.");
        target.deactivate();
    }

    @Transactional
    public void updateByAdmin(Long userId, String actorEmail, AdminUserEditForm form) {
        User actor = requireAdmin(actorEmail);
        User target = get(userId);
        if (target.getRole() == Role.ADMIN) throw new IllegalArgumentException("Không thể sửa tài khoản ADMIN tại màn hình này.");
        if (form.getRole() != Role.CUSTOMER && form.getRole() != Role.STAFF) {
            throw new IllegalArgumentException("Chỉ được gán vai trò CUSTOMER hoặc STAFF.");
        }
        if (actor.getId().equals(target.getId()) && !form.isActive()) {
            throw new IllegalArgumentException("Không thể tự vô hiệu hóa tài khoản đang đăng nhập.");
        }
        target.updateAdmin(form.getRole(), form.isActive());
    }

    private User requireAdmin(String email) {
        User actor = profile(email);
        if (actor.getRole() != Role.ADMIN) throw new IllegalArgumentException("Chỉ ADMIN mới được quản lý tài khoản.");
        return actor;
    }
}
