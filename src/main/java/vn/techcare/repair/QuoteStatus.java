package vn.techcare.repair;

public enum QuoteStatus {
    PENDING("Chờ khách duyệt"),
    APPROVED("Khách đã đồng ý"),
    REJECTED("Khách từ chối");

    private final String label;

    QuoteStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
