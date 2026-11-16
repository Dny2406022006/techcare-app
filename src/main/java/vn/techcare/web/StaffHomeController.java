package vn.techcare.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import vn.techcare.booking.BookingWorkflowService;
import vn.techcare.repair.RepairService;

@Controller
public class StaffHomeController {
    private final BookingWorkflowService bookings;
    private final RepairService repairs;

    public StaffHomeController(BookingWorkflowService bookings, RepairService repairs) {
        this.bookings = bookings;
        this.repairs = repairs;
    }

    @GetMapping("/staff")
    public String dashboard(@AuthenticationPrincipal UserDetails actor, Model model) {
        model.addAttribute("pendingBookings", bookings.pendingBookings().size());
        model.addAttribute("repairOrders", repairs.listForStaff(actor.getUsername()).size());
        return "staff/home";
    }
}
