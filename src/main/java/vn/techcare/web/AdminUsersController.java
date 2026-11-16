package vn.techcare.web;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.techcare.user.AdminUserForm;
import vn.techcare.user.AdminUserEditForm;
import vn.techcare.user.EmailAlreadyUsedException;
import vn.techcare.user.Role;
import vn.techcare.user.UserService;

@Controller
@RequestMapping("/admin/users")
public class AdminUsersController {
    private final UserService users;

    public AdminUsersController(UserService users) { this.users = users; }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", users.allUsers());
        return "admin/users/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new AdminUserForm());
        model.addAttribute("roles", new Role[]{Role.CUSTOMER, Role.STAFF});
        return "admin/users/form";
    }

    @PostMapping("/new")
    public String create(@AuthenticationPrincipal UserDetails actor, @Valid @ModelAttribute("form") AdminUserForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                users.createByAdmin(actor.getUsername(), form);
                redirect.addFlashAttribute("message", "Đã tạo tài khoản.");
                return "redirect:/admin/users";
            } catch (EmailAlreadyUsedException ex) {
                errors.rejectValue("email", "email.used", "Email này đã được đăng ký.");
            } catch (IllegalArgumentException ex) {
                errors.reject("user.invalid", ex.getMessage());
            }
        }
        model.addAttribute("roles", new Role[]{Role.CUSTOMER, Role.STAFF});
        return "admin/users/form";
    }

    @GetMapping("/{userId}/edit")
    public String editForm(@PathVariable Long userId, Model model) {
        var user = users.get(userId);
        if (user.getRole() == Role.ADMIN) throw new IllegalArgumentException("Không thể sửa tài khoản ADMIN tại màn hình này.");
        AdminUserEditForm form = new AdminUserEditForm();
        form.setRole(user.getRole());
        form.setActive(user.isActive());
        model.addAttribute("form", form);
        model.addAttribute("user", user);
        model.addAttribute("roles", new Role[]{Role.CUSTOMER, Role.STAFF});
        return "admin/users/edit";
    }

    @PostMapping("/{userId}/edit")
    public String update(@PathVariable Long userId, @AuthenticationPrincipal UserDetails actor,
                         @Valid @ModelAttribute("form") AdminUserEditForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                users.updateByAdmin(userId, actor.getUsername(), form);
                redirect.addFlashAttribute("message", "Đã cập nhật vai trò/trạng thái tài khoản.");
                return "redirect:/admin/users";
            } catch (IllegalArgumentException ex) {
                errors.reject("user.invalid", ex.getMessage());
            }
        }
        var user = users.get(userId);
        model.addAttribute("user", user);
        model.addAttribute("roles", new Role[]{Role.CUSTOMER, Role.STAFF});
        return "admin/users/edit";
    }

    @PostMapping("/{userId}/deactivate")
    public String deactivate(@PathVariable Long userId, @AuthenticationPrincipal UserDetails actor,
                             RedirectAttributes redirect) {
        try {
            users.deactivateByAdmin(userId, actor.getUsername());
            redirect.addFlashAttribute("message", "Đã vô hiệu hóa tài khoản.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }
}
