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
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairService;

@Controller
@RequestMapping("/customer/orders")
public class CustomerRepairController {
    private final RepairService repairs;

    public CustomerRepairController(RepairService repairs) { this.repairs = repairs; }

    @GetMapping("/{orderId}")
    public String detail(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor, Model model) {
        prepare(actor, orderId, model);
        return "customer/orders/detail";
    }

    @PostMapping("/{orderId}/quote-decision")
    public String quoteDecision(@PathVariable Long orderId, @AuthenticationPrincipal UserDetails actor,
                                @RequestParam String decision, RedirectAttributes redirect) {
        try {
            repairs.decideQuote(orderId, actor.getUsername(), QuoteStatus.valueOf(decision));
            redirect.addFlashAttribute("message", "Đã ghi nhận quyết định báo giá.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", "Quyết định không hợp lệ hoặc báo giá đã được xử lý.");
        }
        return "redirect:/customer/orders/" + orderId;
    }

    private void prepare(UserDetails actor, Long orderId, Model model) {
        var order = repairs.getForCustomer(actor.getUsername(), orderId);
        model.addAttribute("order", order);
        model.addAttribute("history", repairs.historyFor(orderId));
        model.addAttribute("payment", repairs.paymentFor(orderId));
    }
}
