package vn.techcare.repair;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RepairStatusForm {
    @NotNull(message = "Hãy chọn trạng thái.")
    private RepairStatus status;

    @Size(max = 1000, message = "Lý do tối đa 1.000 ký tự.")
    private String note;

    public RepairStatus getStatus() { return status; }
    public void setStatus(RepairStatus status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
