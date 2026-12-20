package vn.techcare.user;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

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
        User user = users.findByEmail(normalizeEmail(email))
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
        String email = normalizeEmail(form.getEmail());
        if (users.existsByEmail(email)) {
            throw new IllegalArgumentException("Email này đã được đăng ký.");
        }
        users.save(new User(
                form.getFullName().trim(),
                email,
                passwordEncoder.encode(form.getPassword()),
                clean(form.getPhone()),
                Role.CUSTOMER
        ));
    }

    public User profile(String email) {
        return users.findByEmail(normalizeEmail(email))
                .filter(User::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
    }

    @Transactional
    public void updateProfile(String email, ProfileForm form) {
        User user = profile(email);
        user.updateProfile(form.getFullName().trim(), clean(form.getPhone()));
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

    public List<User> allUsers() {
        return users.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void createByAdmin(String actorEmail, AdminUserForm form) {
        requireAdmin(actorEmail);
        String email = normalizeEmail(form.getEmail());
        if (form.getRole() != Role.CUSTOMER && form.getRole() != Role.STAFF) {
            throw new IllegalArgumentException("Chỉ được tạo tài khoản CUSTOMER hoặc STAFF.");
        }
        if (users.existsByEmail(email)) {
            throw new IllegalArgumentException("Email này đã được đăng ký.");
        }
        users.save(new User(
                form.getFullName().trim(),
                email,
                passwordEncoder.encode(form.getPassword()),
                clean(form.getPhone()),
                form.getRole()
        ));
    }

    @Transactional
    public void updateByAdmin(Long userId, String actorEmail, AdminUserEditForm form) {
        User actor = requireAdmin(actorEmail);
        User target = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Không thể sửa tài khoản ADMIN tại màn hình này.");
        }
        if (form.getRole() != Role.CUSTOMER && form.getRole() != Role.STAFF) {
            throw new IllegalArgumentException("Chỉ được gán vai trò CUSTOMER hoặc STAFF.");
        }
        if (actor.getId().equals(target.getId()) && !form.isActive()) {
            throw new IllegalArgumentException("Không thể tự vô hiệu hóa tài khoản đang đăng nhập.");
        }
        target.updateAdmin(form.getRole(), form.isActive());
    }

    @Transactional
    public void deleteByAdmin(Long userId, String actorEmail) {
        User actor = requireAdmin(actorEmail);
        User target = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Không thể xoá tài khoản ADMIN.");
        }
        if (actor.getId().equals(target.getId())) {
            throw new IllegalArgumentException("Không thể tự xoá tài khoản đang đăng nhập.");
        }
        try {
            users.delete(target);
            users.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Không thể xoá tài khoản này vì đã có dữ liệu liên quan. Hãy vô hiệu hóa tài khoản thay vì xoá.");
        }
    }

    private User requireAdmin(String email) {
        User actor = profile(email);
        if (actor.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Chỉ ADMIN mới được quản lý tài khoản.");
        }
        return actor;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
