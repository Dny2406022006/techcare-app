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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.techcare.booking.BookingRepository;
import vn.techcare.payment.PaymentForm;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.repair.DiagnosisForm;
import vn.techcare.repair.RepairService;
import vn.techcare.repair.RepairStatusForm;

@Controller
@RequestMapping("/staff/repair-orders")
public class StaffRepairController {
    private final RepairService repairs;
    private final BookingRepository bookings;

    public StaffRepairController(RepairService repairs, BookingRepository bookings) {
        this.repairs = repairs;
        this.bookings = bookings;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails actor, Model model) {
        model.addAttribute("orders", repairs.listForStaff(actor.getUsername()));
        return "staff/repair-orders/list";
    }

    @GetMapping("/{orderId}")
    public String detail(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor, Model model) {
        prepare(actor, orderId, model);
        return "staff/repair-orders/detail";
    }

    @PostMapping("/{orderId}/assignment")
    public String assign(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor,
                         @RequestParam Long technicianId, RedirectAttributes redirect) {
        try {
            repairs.assignTechnician(orderId, actor.getUsername(), technicianId);
            redirect.addFlashAttribute("message", "Đã phân công kỹ thuật viên.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/staff/repair-orders/" + orderId;
    }

    @PostMapping("/{orderId}/diagnosis")
    public String diagnosis(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor,
                            @Valid @ModelAttribute("diagnosisForm") DiagnosisForm form,
                            BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            prepare(actor, orderId, model);
            return "staff/repair-orders/detail";
        }
        try {
            repairs.updateDiagnosis(orderId, actor.getUsername(), form);
            redirect.addFlashAttribute("message", "Đã lưu chẩn đoán và gửi báo giá cho khách.");
            return "redirect:/staff/repair-orders/" + orderId;
        } catch (IllegalArgumentException ex) {
            errors.reject("diagnosis.invalid", ex.getMessage());
            prepare(actor, orderId, model);
            return "staff/repair-orders/detail";
        }
    }

    @PostMapping("/{orderId}/status")
    public String status(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor,
                         @Valid @ModelAttribute("statusForm") RepairStatusForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            prepare(actor, orderId, model);
            return "staff/repair-orders/detail";
        }
        try {
            repairs.transition(orderId, actor.getUsername(), form.getStatus(), form.getNote());
            redirect.addFlashAttribute("message", "Đã cập nhật trạng thái phiếu.");
            return "redirect:/staff/repair-orders/" + orderId;
        } catch (IllegalArgumentException ex) {
            errors.reject("status.invalid", ex.getMessage());
            prepare(actor, orderId, model);
            return "staff/repair-orders/detail";
        }
    }

    @PostMapping("/{orderId}/payment")
    public String payment(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor,
                          @Valid @ModelAttribute("paymentForm") PaymentForm form,
                          BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            prepare(actor, orderId, model);
            return "staff/repair-orders/detail";
        }
        try {
            repairs.recordPayment(orderId, actor.getUsername(), form);
            redirect.addFlashAttribute("message", "Đã lưu chi phí cuối và trạng thái thanh toán.");
            return "redirect:/staff/repair-orders/" + orderId;
        } catch (IllegalArgumentException ex) {
            errors.reject("payment.invalid", ex.getMessage());
            prepare(actor, orderId, model);
            return "staff/repair-orders/detail";
        }
    }

    private void prepare(UserDetails actor, Long orderId, Model model) {
        var order = repairs.getForStaff(actor.getUsername(), orderId);
        model.addAttribute("order", order);
        model.addAttribute("booking", bookings.findById(order.getBookingId()).orElse(null));
        model.addAttribute("history", repairs.historyFor(orderId));
        var payment = repairs.paymentFor(orderId);
        model.addAttribute("payment", payment);
        model.addAttribute("technicians", repairs.technicians());
        if (!model.containsAttribute("diagnosisForm")) {
            DiagnosisForm diagnosis = new DiagnosisForm();
            diagnosis.setDiagnosis(order.getDiagnosis());
            diagnosis.setRepairNote(order.getRepairNote());
            diagnosis.setEstimatedCost(order.getEstimatedCost());
            model.addAttribute("diagnosisForm", diagnosis);
        }
        if (!model.containsAttribute("statusForm")) model.addAttribute("statusForm", new RepairStatusForm());
        if (!model.containsAttribute("paymentForm")) {
            PaymentForm form = new PaymentForm();
            form.setFinalCost(order.getFinalCost());
            if (payment != null) {
                form.setMethod(payment.getMethod());
                form.setPaid(payment.getStatus() == PaymentStatus.PAID);
            } else {
                form.setMethod(PaymentMethod.CASH);
            }
            model.addAttribute("paymentForm", form);
        }
    }
}
