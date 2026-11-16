package vn.techcare.user;

import jakarta.validation.constraints.NotNull;

public class AdminUserEditForm {
    @NotNull(message = "Hãy chọn vai trò.")
    private Role role;
    private boolean active;

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
