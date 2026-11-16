package vn.techcare.device;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DeviceForm {
    @NotBlank(message = "Hãy nhập tên thiết bị.")
    @Size(max = 100, message = "Tên thiết bị tối đa 100 ký tự.")
    private String deviceName;

    @Size(max = 120, message = "Model tối đa 120 ký tự.")
    private String model;

    @Size(max = 120, message = "Số serial tối đa 120 ký tự.")
    private String serialNumber;

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
}
