package vn.techcare.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.techcare.catalog.CatalogForm;
import vn.techcare.catalog.CatalogService;

@Controller
@RequestMapping("/admin/services")
public class AdminCatalogController {
    private final CatalogService catalog;

    public AdminCatalogController(CatalogService catalog) { this.catalog = catalog; }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("services", catalog.allServices());
        return "admin/services/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new CatalogForm());
        model.addAttribute("serviceId", null);
        return "admin/services/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") CatalogForm form, BindingResult errors,
                        Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("serviceId", null);
            return "admin/services/form";
        }
        try {
            catalog.create(form);
            redirect.addFlashAttribute("message", "Đã tạo dịch vụ.");
            return "redirect:/admin/services";
        } catch (IllegalArgumentException ex) {
            errors.reject("service.invalid", ex.getMessage());
            model.addAttribute("serviceId", null);
            return "admin/services/form";
        }
    }

    @GetMapping("/{serviceId}/edit")
    public String editForm(@PathVariable Long serviceId, Model model) {
        var service = catalog.get(serviceId);
        CatalogForm form = new CatalogForm();
        form.setName(service.getName());
        form.setDescription(service.getDescription());
        form.setBasePrice(service.getBasePrice());
        model.addAttribute("form", form);
        model.addAttribute("serviceId", serviceId);
        return "admin/services/form";
    }

    @PostMapping("/{serviceId}/edit")
    public String update(@PathVariable Long serviceId, @Valid @ModelAttribute("form") CatalogForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                catalog.update(serviceId, form);
                redirect.addFlashAttribute("message", "Đã cập nhật dịch vụ.");
                return "redirect:/admin/services";
            } catch (IllegalArgumentException ex) {
                errors.reject("service.invalid", ex.getMessage());
            }
        }
        model.addAttribute("serviceId", serviceId);
        return "admin/services/form";
    }

    @PostMapping("/{serviceId}/deactivate")
    public String deactivate(@PathVariable Long serviceId, RedirectAttributes redirect) {
        try {
            catalog.deactivate(serviceId);
            redirect.addFlashAttribute("message", "Đã ngừng hiển thị dịch vụ.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/services";
    }
}
