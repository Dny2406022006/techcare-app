package vn.techcare.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.techcare.booking.BookingWorkflowService;

@Controller
@RequestMapping("/staff/bookings")
public class StaffBookingController {
    private final BookingWorkflowService workflow;

    public StaffBookingController(BookingWorkflowService workflow) { this.workflow = workflow; }

    @GetMapping
    public String queue(Model model) {
        model.addAttribute("bookings", workflow.pendingBookings());
        return "staff/bookings/list";
    }

    @PostMapping("/{bookingId}/accept")
    public String confirm(@PathVariable Long bookingId, @AuthenticationPrincipal UserDetails actor,
                          RedirectAttributes redirect) {
        try {
            workflow.confirm(bookingId, actor.getUsername());
            redirect.addFlashAttribute("message", "Đã tiếp nhận booking #" + bookingId + " và tạo phiếu sửa chữa.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/staff/bookings";
    }

    @PostMapping("/{bookingId}/reject")
    public String reject(@PathVariable Long bookingId, @AuthenticationPrincipal UserDetails actor,
                         @RequestParam String decisionNote,
                         RedirectAttributes redirect) {
        try {
            workflow.reject(bookingId, actor.getUsername(), decisionNote);
            redirect.addFlashAttribute("message", "Đã từ chối booking #" + bookingId + ".");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/staff/bookings";
    }
}
