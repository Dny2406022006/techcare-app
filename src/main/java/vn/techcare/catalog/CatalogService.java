package vn.techcare.catalog;

import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@org.springframework.stereotype.Service
public class CatalogService {
    private final ServiceRepository services;

    public CatalogService(ServiceRepository services) {
        this.services = services;
    }

    public List<Service> activeServices() {
        return services.findByActiveTrueOrderByIdAsc();
    }

    public List<Service> allServices() {
        return services.findAllByOrderByIdAsc();
    }

    public Service get(Long id) {
        return services.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dịch vụ."));
    }

    @Transactional
    public void create(CatalogForm form) {
        validateName(form.getName(), null);
        validatePrice(form.getBasePrice());
        services.save(new Service(form.getName().trim(), clean(form.getDescription()), form.getBasePrice()));
    }

    @Transactional
    public void update(Long id, CatalogForm form) {
        Service service = get(id);
        validateName(form.getName(), id);
        validatePrice(form.getBasePrice());
        service.update(form.getName().trim(), clean(form.getDescription()), form.getBasePrice());
    }

    @Transactional
    public void deactivate(Long id) {
        get(id).deactivate();
    }

    @Transactional
    public void activate(Long id) {
        get(id).activate();
    }

    private void validateName(String name, Long excludingId) {
        boolean exists = excludingId == null
                ? services.existsByNameIgnoreCase(name.trim())
                : services.existsByNameIgnoreCaseAndIdNot(name.trim(), excludingId);
        if (exists) {
            throw new IllegalArgumentException("Tên dịch vụ đã tồn tại.");
        }
    }

    private void validatePrice(BigDecimal price) {
        if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 0 || price.precision() > 12) {
            throw new IllegalArgumentException("Giá phải là số VND nguyên từ 0 đến 999.999.999.999.");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
