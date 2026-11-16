package vn.techcare.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import vn.techcare.user.EmailAlreadyUsedException;
import vn.techcare.user.RegistrationForm;
import vn.techcare.user.UserService;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("form") RegistrationForm form,
            BindingResult errors
    ) {
        if (errors.hasErrors()) {
            form.setPassword(null);
            return "auth/register";
        }

        try {
            userService.registerCustomer(form);
        } catch (EmailAlreadyUsedException ex) {
            errors.rejectValue("email", "email.used", "Email này đã được đăng ký.");
            form.setPassword(null);
            return "auth/register";
        }
        return "redirect:/login?registered";
    }
}
