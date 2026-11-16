package vn.techcare.web;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.techcare.user.ProfileForm;
import vn.techcare.user.UserService;

@Controller
@RequestMapping("/customer/profile")
public class CustomerProfileController {
    private final UserService users;

    public CustomerProfileController(UserService users) { this.users = users; }

    @GetMapping
    public String form(@AuthenticationPrincipal UserDetails actor, Model model) {
        var user = users.profile(actor.getUsername());
        ProfileForm form = new ProfileForm();
        form.setFullName(user.getFullName());
        form.setPhone(user.getPhone());
        model.addAttribute("form", form);
        model.addAttribute("email", user.getEmail());
        return "customer/profile";
    }

    @PostMapping
    public String update(@AuthenticationPrincipal UserDetails actor, @Valid @ModelAttribute("form") ProfileForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("email", actor.getUsername());
            return "customer/profile";
        }
        users.updateProfile(actor.getUsername(), form);
        redirect.addFlashAttribute("message", "Đã cập nhật hồ sơ.");
        return "redirect:/customer/profile";
    }
}
