package vn.techcare.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProfileForm {
    @NotBlank(message = "Họ tên không được để trống.")
    @Size(max = 120, message = "Họ tên tối đa 120 ký tự.")
    private String fullName;

    @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự.")
    private String phone;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
