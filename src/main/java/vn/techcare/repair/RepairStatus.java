package vn.techcare.repair;

public enum RepairStatus {
    CONFIRMED("Đã tiếp nhận"),
    IN_PROGRESS("Đang sửa chữa"),
    COMPLETED("Hoàn tất"),
    CANCELLED("Đã hủy");

    private final String label;

    RepairStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
