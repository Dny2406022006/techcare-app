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
import vn.techcare.booking.BookingForm;
import vn.techcare.booking.BookingService;
import vn.techcare.catalog.CatalogService;
import vn.techcare.device.DeviceService;
import vn.techcare.repair.RepairOrderRepository;

@Controller
@RequestMapping("/customer/bookings")
public class CustomerBookingController {
    private final BookingService bookings;
    private final DeviceService devices;
    private final CatalogService catalog;
    private final RepairOrderRepository orders;

    public CustomerBookingController(BookingService bookings, DeviceService devices, CatalogService catalog, RepairOrderRepository orders) {
        this.bookings = bookings;
        this.devices = devices;
        this.catalog = catalog;
        this.orders = orders;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails actor, Model model) {
        model.addAttribute("bookings", bookings.listForCustomer(actor.getUsername()));
        return "customer/bookings/list";
    }

    @GetMapping("/{bookingId}")
    public String detail(@PathVariable Long bookingId, @AuthenticationPrincipal UserDetails actor, Model model) {
        var booking = bookings.getForCustomer(actor.getUsername(), bookingId);
        model.addAttribute("booking", booking);
        model.addAttribute("order", orders.findByBookingId(bookingId).orElse(null));
        return "customer/bookings/detail";
    }

    @PostMapping("/{bookingId}/cancel")
    public String cancel(@PathVariable Long bookingId, @AuthenticationPrincipal UserDetails actor, RedirectAttributes redirect) {
        try {
            bookings.cancelForCustomer(actor.getUsername(), bookingId);
            redirect.addFlashAttribute("message", "Đã hủy yêu cầu đặt lịch.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/customer/bookings/" + bookingId;
    }

    @GetMapping("/new")
    public String newForm(@AuthenticationPrincipal UserDetails actor, Model model) {
        prepareForm(actor, model);
        return "customer/bookings/form";
    }

    @PostMapping("/new")
    public String create(@AuthenticationPrincipal UserDetails actor,
                         @Valid @ModelAttribute("form") BookingForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            prepareForm(actor, model);
            return "customer/bookings/form";
        }
        try {
            Long id = bookings.create(actor.getUsername(), form);
            redirect.addFlashAttribute("message", "Đã gửi yêu cầu đặt lịch #" + id + ".");
            return "redirect:/customer/bookings";
        } catch (IllegalArgumentException ex) {
            errors.reject("booking.invalid", ex.getMessage());
            prepareForm(actor, model);
            return "customer/bookings/form";
        }
    }

    private void prepareForm(UserDetails actor, Model model) {
        model.addAttribute("devices", devices.listForCustomer(actor.getUsername()));
        model.addAttribute("services", catalog.activeServices());
        model.addAttribute("form", model.containsAttribute("form") ? model.getAttribute("form") : new BookingForm());
    }
}
