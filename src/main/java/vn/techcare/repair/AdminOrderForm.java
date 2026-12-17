package vn.techcare.repair;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.techcare.booking.BookingStatus;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AdminOrderForm {

    @NotBlank(message = "Hãy nhập tên thiết bị.")
    @Size(max = 100, message = "Tên thiết bị tối đa 100 ký tự.")
    private String deviceName;

    @Size(max = 120, message = "Model tối đa 120 ký tự.")
    private String model;

    @Size(max = 120, message = "Số serial tối đa 120 ký tự.")
    private String serialNumber;

    @NotEmpty(message = "Hãy chọn ít nhất một dịch vụ.")
    private List<Long> serviceIds;

    @NotNull(message = "Hãy nhập thời gian mong muốn.")
    private LocalDateTime requestedAt;

    @NotBlank(message = "Hãy nhập mô tả tình trạng lỗi.")
    @Size(max = 4000, message = "Mô tả lỗi tối đa 4.000 ký tự.")
    private String faultDescription;

    @NotNull(message = "Hãy chọn trạng thái đặt lịch.")
    private BookingStatus bookingStatus;

    @Size(max = 1000, message = "Ghi chú phản hồi tối đa 1.000 ký tự.")
    private String decisionNote;

    private Long technicianId;
    private RepairStatus orderStatus;

    @Size(max = 4000, message = "Chẩn đoán tối đa 4.000 ký tự.")
    private String diagnosis;

    @Size(max = 4000, message = "Ghi chú sửa chữa tối đa 4.000 ký tự.")
    private String repairNote;

    private BigDecimal estimatedCost;
    private QuoteStatus quoteStatus;
    private BigDecimal finalCost;
    private PaymentStatus paymentStatus;
    private PaymentMethod paymentMethod;

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public List<Long> getServiceIds() { return serviceIds; }
    public void setServiceIds(List<Long> serviceIds) { this.serviceIds = serviceIds; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    public String getFaultDescription() { return faultDescription; }
    public void setFaultDescription(String faultDescription) { this.faultDescription = faultDescription; }
    public BookingStatus getBookingStatus() { return bookingStatus; }
    public void setBookingStatus(BookingStatus bookingStatus) { this.bookingStatus = bookingStatus; }
    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
    public Long getTechnicianId() { return technicianId; }
    public void setTechnicianId(Long technicianId) { this.technicianId = technicianId; }
    public RepairStatus getOrderStatus() { return orderStatus; }
    public void setOrderStatus(RepairStatus orderStatus) { this.orderStatus = orderStatus; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getRepairNote() { return repairNote; }
    public void setRepairNote(String repairNote) { this.repairNote = repairNote; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public QuoteStatus getQuoteStatus() { return quoteStatus; }
    public void setQuoteStatus(QuoteStatus quoteStatus) { this.quoteStatus = quoteStatus; }
    public BigDecimal getFinalCost() { return finalCost; }
    public void setFinalCost(BigDecimal finalCost) { this.finalCost = finalCost; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
}
