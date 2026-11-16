package vn.techcare.payment;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class PaymentForm {
    @NotNull(message = "Hãy nhập tổng chi phí cuối cùng.")
    @DecimalMin(value = "0", message = "Chi phí không được âm.")
    @Digits(integer = 12, fraction = 0, message = "Chi phí phải là số VND nguyên, tối đa 12 chữ số.")
    private BigDecimal finalCost;

    @NotNull(message = "Hãy chọn phương thức thanh toán.")
    private PaymentMethod method;

    private boolean paid;

    public BigDecimal getFinalCost() { return finalCost; }
    public void setFinalCost(BigDecimal finalCost) { this.finalCost = finalCost; }
    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
}
