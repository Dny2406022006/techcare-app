package vn.techcare.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class CatalogForm {
    @NotBlank(message = "Tên dịch vụ không được để trống.")
    @Size(max = 120, message = "Tên dịch vụ tối đa 120 ký tự.")
    private String name;

    @Size(max = 4000, message = "Mô tả tối đa 4.000 ký tự.")
    private String description;

    @NotNull(message = "Hãy nhập giá cơ bản.")
    @DecimalMin(value = "0", message = "Giá không được âm.")
    @Digits(integer = 12, fraction = 0, message = "Giá phải là số VND nguyên, tối đa 12 chữ số.")
    private BigDecimal basePrice;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
}
