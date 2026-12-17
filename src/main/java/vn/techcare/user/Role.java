package vn.techcare.user;

public enum Role {
    CUSTOMER("Khách hàng"),
    STAFF("Nhân viên kỹ thuật"),
    ADMIN("Quản trị viên");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
