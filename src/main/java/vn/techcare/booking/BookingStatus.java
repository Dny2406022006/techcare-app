package vn.techcare.booking;

public enum BookingStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã tiếp nhận"),
    CANCELLED("Đã hủy");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
