package vn.techcare.catalog;

import java.util.List;
import java.math.BigDecimal;

@org.springframework.stereotype.Service
public class CatalogService {
    private final ServiceRepository services;

    public CatalogService(ServiceRepository services) {
        this.services = services;
    }

    public List<vn.techcare.catalog.Service> activeServices() {
        return services.findByActiveTrueOrderByNameAsc();
    }

    public List<vn.techcare.catalog.Service> allServices() { return services.findAllByOrderByNameAsc(); }

    public vn.techcare.catalog.Service get(Long id) {
        return services.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dịch vụ."));
    }

    @org.springframework.transaction.annotation.Transactional
    public void create(CatalogForm form) {
        validateName(form.getName(), null);
        validatePrice(form.getBasePrice());
        services.save(new vn.techcare.catalog.Service(form.getName().trim(), clean(form.getDescription()), form.getBasePrice()));
    }

    @org.springframework.transaction.annotation.Transactional
    public void update(Long id, CatalogForm form) {
        var service = get(id);
        validateName(form.getName(), id);
        validatePrice(form.getBasePrice());
        service.update(form.getName().trim(), clean(form.getDescription()), form.getBasePrice());
    }

    @org.springframework.transaction.annotation.Transactional
    public void deactivate(Long id) { get(id).deactivate(); }

    private void validateName(String name, Long excludingId) {
        boolean exists = excludingId == null
                ? services.existsByNameIgnoreCase(name.trim())
                : services.existsByNameIgnoreCaseAndIdNot(name.trim(), excludingId);
        if (exists) throw new IllegalArgumentException("Tên dịch vụ đã tồn tại.");
    }

    private void validatePrice(BigDecimal price) {
        if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 0 || price.precision() > 12) {
            throw new IllegalArgumentException("Giá phải là số VND nguyên từ 0 đến 999.999.999.999.");
        }
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
