package vn.techcare.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import vn.techcare.booking.BookingRepository;
import vn.techcare.booking.BookingStatus;
import vn.techcare.catalog.ServiceRepository;
import vn.techcare.payment.PaymentRepository;
import vn.techcare.repair.RepairOrderRepository;
import vn.techcare.repair.RepairStatus;
import vn.techcare.user.UserRepository;

@Controller
public class AdminHomeController {
    private final UserRepository users;
    private final ServiceRepository services;
    private final BookingRepository bookings;
    private final RepairOrderRepository orders;
    private final PaymentRepository payments;

    public AdminHomeController(UserRepository users, ServiceRepository services, BookingRepository bookings,
                               RepairOrderRepository orders, PaymentRepository payments) {
        this.users = users;
        this.services = services;
        this.bookings = bookings;
        this.orders = orders;
        this.payments = payments;
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("userCount", users.count());
        model.addAttribute("serviceCount", services.countByActiveTrue());
        model.addAttribute("pendingBookings", bookings.countByStatus(BookingStatus.PENDING));
        model.addAttribute("activeRepairs", orders.countByStatus(RepairStatus.IN_PROGRESS));
        model.addAttribute("paidTotal", payments.sumPaidAmount());
        return "admin/home";
    }
}
