package vn.techcare.payment;

public enum PaymentMethod {
    CASH("Tiền mặt"),
    TRANSFER("Chuyển khoản"),
    OTHER("Khác");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
