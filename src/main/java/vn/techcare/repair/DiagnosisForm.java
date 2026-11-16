package vn.techcare.repair;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class DiagnosisForm {
    @NotBlank(message = "Hãy nhập kết quả chẩn đoán.")
    @Size(max = 4000, message = "Chẩn đoán tối đa 4.000 ký tự.")
    private String diagnosis;

    @Size(max = 4000, message = "Ghi chú tối đa 4.000 ký tự.")
    private String repairNote;

    @NotNull(message = "Hãy nhập chi phí ước tính.")
    @DecimalMin(value = "0", message = "Chi phí không được âm.")
    @Digits(integer = 12, fraction = 0, message = "Chi phí phải là số VND nguyên, tối đa 12 chữ số.")
    private BigDecimal estimatedCost;

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getRepairNote() { return repairNote; }
    public void setRepairNote(String repairNote) { this.repairNote = repairNote; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
}
