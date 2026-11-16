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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.techcare.device.DeviceForm;
import vn.techcare.device.DeviceService;

@Controller
public class CustomerDeviceController {
    private final DeviceService devices;

    public CustomerDeviceController(DeviceService devices) { this.devices = devices; }

    @GetMapping("/customer/devices")
    public String list(@AuthenticationPrincipal UserDetails actor, Model model) {
        model.addAttribute("devices", devices.listForCustomer(actor.getUsername()));
        return "customer/devices/list";
    }

    @GetMapping("/customer/devices/new")
    public String newForm(Model model) {
        model.addAttribute("form", new DeviceForm());
        return "customer/devices/form";
    }

    @PostMapping("/customer/devices/new")
    public String create(@AuthenticationPrincipal UserDetails actor,
                         @Valid @ModelAttribute("form") DeviceForm form,
                         BindingResult errors) {
        if (errors.hasErrors()) return "customer/devices/form";
        devices.addForCustomer(actor.getUsername(), form);
        return "redirect:/customer/devices?created";
    }

    @GetMapping("/{deviceId}/edit")
    public String editForm(@PathVariable Long deviceId, @AuthenticationPrincipal UserDetails actor, Model model) {
        var device = devices.getForCustomer(actor.getUsername(), deviceId);
        DeviceForm form = new DeviceForm();
        form.setDeviceName(device.getDeviceName());
        form.setModel(device.getModel());
        form.setSerialNumber(device.getSerialNumber());
        model.addAttribute("form", form);
        model.addAttribute("deviceId", deviceId);
        return "customer/devices/form";
    }

    @PostMapping("/{deviceId}/edit")
    public String update(@PathVariable Long deviceId, @AuthenticationPrincipal UserDetails actor,
                         @Valid @ModelAttribute("form") DeviceForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("deviceId", deviceId);
            return "customer/devices/form";
        }
        try {
            devices.updateForCustomer(actor.getUsername(), deviceId, form);
            redirect.addFlashAttribute("message", "Đã cập nhật thiết bị.");
            return "redirect:/customer/devices";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/devices";
        }
    }

    @PostMapping("/{deviceId}/delete")
    public String delete(@PathVariable Long deviceId, @AuthenticationPrincipal UserDetails actor,
                         RedirectAttributes redirect) {
        try {
            devices.deleteForCustomer(actor.getUsername(), deviceId);
            redirect.addFlashAttribute("message", "Đã xóa thiết bị.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/customer/devices";
    }
}
