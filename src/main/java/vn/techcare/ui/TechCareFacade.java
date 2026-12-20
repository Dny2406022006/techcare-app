package vn.techcare.ui;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingForm;
import vn.techcare.booking.BookingRepository;
import vn.techcare.booking.BookingService;
import vn.techcare.booking.BookingStatus;
import vn.techcare.booking.BookingWorkflowService;
import vn.techcare.catalog.CatalogForm;
import vn.techcare.catalog.CatalogService;
import vn.techcare.catalog.Service;
import vn.techcare.catalog.ServiceRepository;
import vn.techcare.device.Device;
import vn.techcare.device.DeviceRepository;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentForm;
import vn.techcare.payment.PaymentRepository;
import vn.techcare.repair.AdminOrderForm;
import vn.techcare.repair.DiagnosisForm;
import vn.techcare.repair.OrderHistory;
import vn.techcare.repair.OrderHistoryRepository;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairOrderRepository;
import vn.techcare.repair.RepairService;
import vn.techcare.repair.RepairStatus;
import vn.techcare.user.AdminUserEditForm;
import vn.techcare.user.AdminUserForm;
import vn.techcare.user.ChangePasswordForm;
import vn.techcare.user.ProfileForm;
import vn.techcare.user.RegistrationForm;
import vn.techcare.user.Role;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;
import vn.techcare.user.UserService;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class TechCareFacade {

    public static final String UNCLAIMED_TECH_LABEL = "Chưa ai nhận";

    public record CustomerBookingView(
            Booking booking,
            Device device,
            String deviceLabel,
            String serviceName,
            RepairOrder order,
            String technicianName,
            Payment payment,
            List<HistoryView> history
    ) {}

    public record StaffBookingView(
            Booking booking,
            String deviceLabel,
            String serviceName,
            String technicianName,
            boolean claimable
    ) {}

    public record StaffOrderView(
            RepairOrder order,
            Booking booking,
            String customerLabel,
            String deviceLabel,
            String serviceName,
            String technicianName,
            Payment payment,
            List<HistoryView> history
    ) {}

    public record AdminOrderView(
            Booking booking,
            User customer,
            Device device,
            String serviceName,
            RepairOrder order,
            String technicianName,
            Payment payment,
            List<HistoryView> history
    ) {}

    public record HistoryView(OrderHistory entry, String actorName) {}

    public record AdminStats(
            long userCount,
            long activeServiceCount,
            long pendingBookings,
            long activeRepairs,
            BigDecimal paidTotal
    ) {}

    private final Validator validator;
    private final UserService userService;
    private final CatalogService catalogService;
    private final BookingService bookingService;
    private final BookingWorkflowService bookingWorkflow;
    private final RepairService repairService;

    private final UserRepository userRepo;
    private final DeviceRepository deviceRepo;
    private final ServiceRepository serviceRepo;
    private final BookingRepository bookingRepo;
    private final RepairOrderRepository orderRepo;
    private final OrderHistoryRepository historyRepo;
    private final PaymentRepository paymentRepo;

    public TechCareFacade(Validator validator,
                          UserService userService,
                          CatalogService catalogService,
                          BookingService bookingService,
                          BookingWorkflowService bookingWorkflow,
                          RepairService repairService,
                          UserRepository userRepo,
                          DeviceRepository deviceRepo,
                          ServiceRepository serviceRepo,
                          BookingRepository bookingRepo,
                          RepairOrderRepository orderRepo,
                          OrderHistoryRepository historyRepo,
                          PaymentRepository paymentRepo) {
        this.validator = validator;
        this.userService = userService;
        this.catalogService = catalogService;
        this.bookingService = bookingService;
        this.bookingWorkflow = bookingWorkflow;
        this.repairService = repairService;
        this.userRepo = userRepo;
        this.deviceRepo = deviceRepo;
        this.serviceRepo = serviceRepo;
        this.bookingRepo = bookingRepo;
        this.orderRepo = orderRepo;
        this.historyRepo = historyRepo;
        this.paymentRepo = paymentRepo;
    }

    public <T> void validate(T form) {
        var violations = validator.validate(form);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .distinct()
                    .sorted()
                    .collect(Collectors.joining("\n"));
            throw new IllegalArgumentException(message);
        }
    }

    // --- Auth & User ---
    public User login(String email, String password) {
        return userService.authenticate(email, password);
    }

    public void registerCustomer(RegistrationForm form) {
        validate(form);
        userService.registerCustomer(form);
    }

    public User profile(String email) {
        return userService.profile(email);
    }

    public void updateProfile(String email, ProfileForm form) {
        validate(form);
        userService.updateProfile(email, form);
    }

    public void changePassword(String email, ChangePasswordForm form) {
        validate(form);
        userService.changePassword(email, form);
    }

    // --- Catalog ---
    public List<Service> activeServices() {
        return catalogService.activeServices();
    }

    public List<Service> allServices() {
        return catalogService.allServices();
    }

    public void createService(CatalogForm form) {
        validate(form);
        catalogService.create(form);
    }

    public void updateService(Long id, CatalogForm form) {
        validate(form);
        catalogService.update(id, form);
    }

    public void setServiceActive(Long id, boolean active) {
        if (active) {
            catalogService.activate(id);
        } else {
            catalogService.deactivate(id);
        }
    }

    // --- Customer Bookings & Repair Tracking ---
    @Transactional(readOnly = true)
    public List<CustomerBookingView> customerBookings(String email) {
        List<Booking> list = bookingService.listForCustomer(email);
        if (list.isEmpty()) return List.of();

        Map<Long, Device> devices = loadDevices(list);
        Map<Long, Service> services = loadServices(list);
        Map<Long, RepairOrder> ordersByBooking = loadOrdersByBooking(list);
        List<Long> orderIds = ordersByBooking.values().stream().map(RepairOrder::getId).filter(Objects::nonNull).toList();
        Map<Long, Payment> paymentsByOrder = loadPaymentsByOrder(orderIds);
        Map<Long, List<HistoryView>> historiesByOrder = loadHistoriesByOrder(orderIds);
        Set<Long> techIds = list.stream()
                .map(b -> ordersByBooking.get(b.getId()))
                .filter(Objects::nonNull)
                .map(RepairOrder::getTechnicianId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> techs = techIds.isEmpty() ? Map.of() : mapById(userRepo.findAllById(techIds), User::getId);

        return list.stream().map(b -> {
            Device device = devices.get(b.getDeviceId());
            RepairOrder order = ordersByBooking.get(b.getId());
            String techName = order == null ? null : resolveTechName(order.getTechnicianId(), techs, UNCLAIMED_TECH_LABEL);
            Payment payment = order == null ? null : paymentsByOrder.get(order.getId());
            List<HistoryView> history = order == null ? List.of() : historiesByOrder.getOrDefault(order.getId(), List.of());
            return new CustomerBookingView(
                    b,
                    device,
                    formatDevice(device, b.getDeviceId()),
                    formatServices(b, services),
                    order,
                    techName,
                    payment,
                    history
            );
        }).toList();
    }

    public Long createBooking(String email, BookingForm form) {
        validate(form);
        return bookingService.create(email, form);
    }

    public void updateCustomerBooking(String email, Long bookingId, BookingForm form) {
        validate(form);
        bookingService.updateForCustomer(email, bookingId, form);
    }

    public void deleteCustomerBooking(String email, Long bookingId) {
        bookingService.deleteForCustomer(email, bookingId);
    }

    public void decideQuote(String email, Long orderId, QuoteStatus decision) {
        repairService.decideQuote(orderId, email, decision);
    }

    // --- Staff Bookings & Repair Orders ---
    @Transactional(readOnly = true)
    public List<StaffBookingView> incomingBookings() {
        List<Booking> list = bookingRepo.findAllByOrderByCreatedAtDesc();
        if (list.isEmpty()) return List.of();

        Map<Long, Device> devices = loadDevices(list);
        Map<Long, Service> services = loadServices(list);
        Map<Long, RepairOrder> ordersByBooking = loadOrdersByBooking(list);
        Set<Long> techIds = ordersByBooking.values().stream()
                .map(RepairOrder::getTechnicianId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> techs = techIds.isEmpty() ? Map.of() : mapById(userRepo.findAllById(techIds), User::getId);

        return list.stream().map(b -> {
            RepairOrder order = ordersByBooking.get(b.getId());
            String techName = order == null ? null : resolveTechName(order.getTechnicianId(), techs, null);
            boolean claimable = (b.getStatus() == BookingStatus.PENDING)
                    || (b.getStatus() == BookingStatus.CONFIRMED
                    && order != null
                    && order.getStatus() == RepairStatus.CONFIRMED
                    && order.getTechnicianId() == null);
            return new StaffBookingView(
                    b,
                    formatDeviceFull(devices.get(b.getDeviceId()), b.getDeviceId()),
                    formatServices(b, services),
                    techName,
                    claimable
            );
        }).toList();
    }

    public int unclaimedIncomingCount() {
        return bookingWorkflow.incomingBookings().size();
    }

    public Long claimIncomingBooking(Long bookingId, String actorEmail) {
        return bookingWorkflow.claimIncoming(bookingId, actorEmail);
    }

    public void rejectIncomingByAdmin(Long bookingId, String adminEmail, String note) {
        bookingWorkflow.rejectIncomingByAdmin(bookingId, adminEmail, note);
    }

    @Transactional(readOnly = true)
    public List<StaffOrderView> claimedOrders(String actorEmail) {
        List<RepairOrder> orders = repairService.listClaimedByActor(actorEmail);
        if (orders.isEmpty()) return List.of();

        Map<Long, Booking> bookings = mapById(
                bookingRepo.findAllById(orders.stream().map(RepairOrder::getBookingId).collect(Collectors.toSet())),
                Booking::getId);

        Set<Long> userIds = orders.stream().map(RepairOrder::getTechnicianId).filter(Objects::nonNull).collect(Collectors.toSet());
        bookings.values().forEach(b -> userIds.add(b.getCustomerId()));
        Map<Long, User> users = mapById(userRepo.findAllById(userIds), User::getId);

        Map<Long, Device> devices = loadDevices(bookings.values());
        Map<Long, Service> services = loadServices(bookings.values());
        List<Long> orderIds = orders.stream().map(RepairOrder::getId).filter(Objects::nonNull).toList();
        Map<Long, Payment> paymentsByOrder = loadPaymentsByOrder(orderIds);
        Map<Long, List<HistoryView>> historiesByOrder = loadHistoriesByOrder(orderIds);

        return orders.stream().map(o -> {
            Booking b = bookings.get(o.getBookingId());
            String customerLabel = b == null ? "—" : formatCustomer(users.get(b.getCustomerId()), b.getCustomerId());
            String deviceLabel = b == null ? "—" : formatDeviceFull(devices.get(b.getDeviceId()), b.getDeviceId());
            String serviceName = b == null ? "—" : formatServices(b, services);
            String techName = resolveTechName(o.getTechnicianId(), users, UNCLAIMED_TECH_LABEL);
            return new StaffOrderView(
                    o,
                    b,
                    customerLabel,
                    deviceLabel,
                    serviceName,
                    techName,
                    paymentsByOrder.get(o.getId()),
                    historiesByOrder.getOrDefault(o.getId(), List.of())
            );
        }).toList();
    }

    public void saveDiagnosisAndQuote(Long orderId, String staffEmail, DiagnosisForm form) {
        validate(form);
        repairService.updateDiagnosis(orderId, staffEmail, form);
    }

    public void transitionOrder(Long orderId, String staffEmail, RepairStatus target, String note) {
        repairService.transition(orderId, staffEmail, target, note);
    }

    public void recordPayment(Long orderId, String staffEmail, PaymentForm form) {
        validate(form);
        repairService.recordPayment(orderId, staffEmail, form);
    }

    // --- Admin ---
    @Transactional(readOnly = true)
    public AdminStats adminStats() {
        return new AdminStats(
                userRepo.count(),
                serviceRepo.countByActiveTrue(),
                bookingWorkflow.incomingBookings().size(),
                orderRepo.countByStatus(RepairStatus.IN_PROGRESS),
                paymentRepo.sumPaidAmount()
        );
    }

    @Transactional(readOnly = true)
    public List<AdminOrderView> adminAllOrders(String adminEmail) {
        User actor = userService.profile(adminEmail);
        if (actor.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Chỉ ADMIN mới xem được tất cả phiếu sửa chữa.");
        }
        List<Booking> allBookings = bookingRepo.findAllByOrderByCreatedAtDesc();
        if (allBookings.isEmpty()) return List.of();

        Map<Long, Device> devices = loadDevices(allBookings);
        Map<Long, Service> services = loadServices(allBookings);
        Map<Long, RepairOrder> ordersByBooking = loadOrdersByBooking(allBookings);
        List<Long> orderIds = ordersByBooking.values().stream().map(RepairOrder::getId).filter(Objects::nonNull).toList();
        Map<Long, Payment> paymentsByOrder = loadPaymentsByOrder(orderIds);
        Map<Long, List<HistoryView>> historiesByOrder = loadHistoriesByOrder(orderIds);

        Set<Long> userIds = allBookings.stream().map(Booking::getCustomerId).collect(Collectors.toSet());
        ordersByBooking.values().stream().map(RepairOrder::getTechnicianId).filter(Objects::nonNull).forEach(userIds::add);
        Map<Long, User> users = mapById(userRepo.findAllById(userIds), User::getId);

        return allBookings.stream().map(b -> {
            RepairOrder order = ordersByBooking.get(b.getId());
            String techName = order == null ? UNCLAIMED_TECH_LABEL : resolveTechName(order.getTechnicianId(), users, UNCLAIMED_TECH_LABEL);
            Payment payment = order == null ? null : paymentsByOrder.get(order.getId());
            List<HistoryView> history = order == null ? List.of() : historiesByOrder.getOrDefault(order.getId(), List.of());
            return new AdminOrderView(
                    b,
                    users.get(b.getCustomerId()),
                    devices.get(b.getDeviceId()),
                    formatServices(b, services),
                    order,
                    techName,
                    payment,
                    history
            );
        }).toList();
    }

    public List<User> assignableStaff() {
        return repairService.assignableStaff();
    }

    public void updateOrderByAdmin(Long bookingId, String adminEmail, AdminOrderForm form) {
        validate(form);
        repairService.updateFullByAdmin(bookingId, adminEmail, form);
    }

    public void deleteOrderByAdmin(Long bookingId, String adminEmail) {
        repairService.deleteFullByAdmin(bookingId, adminEmail);
    }

    public List<User> allUsers() {
        return userService.allUsers();
    }

    public void createUserByAdmin(String adminEmail, AdminUserForm form) {
        validate(form);
        userService.createByAdmin(adminEmail, form);
    }

    public void updateUserByAdmin(Long userId, String adminEmail, AdminUserEditForm form) {
        validate(form);
        userService.updateByAdmin(userId, adminEmail, form);
    }

    public void deleteUserByAdmin(Long userId, String adminEmail) {
        userService.deleteByAdmin(userId, adminEmail);
    }

    // --- Shared loading & formatting helpers ---
    private Map<Long, Device> loadDevices(Collection<Booking> list) {
        return mapById(deviceRepo.findAllById(list.stream().map(Booking::getDeviceId).collect(Collectors.toSet())), Device::getId);
    }

    private Map<Long, Service> loadServices(Collection<Booking> list) {
        Set<Long> serviceIds = list.stream().flatMap(b -> b.getServiceIds().stream()).collect(Collectors.toSet());
        return mapById(serviceRepo.findAllById(serviceIds), Service::getId);
    }

    private Map<Long, RepairOrder> loadOrdersByBooking(Collection<Booking> list) {
        Set<Long> bookingIds = list.stream().map(Booking::getId).collect(Collectors.toSet());
        if (bookingIds.isEmpty()) return Map.of();
        return mapById(orderRepo.findByBookingIdIn(bookingIds), RepairOrder::getBookingId);
    }

    private Map<Long, Payment> loadPaymentsByOrder(Collection<Long> orderIds) {
        if (orderIds.isEmpty()) return Map.of();
        return mapById(paymentRepo.findByRepairOrderIdIn(orderIds), Payment::getRepairOrderId);
    }

    private Map<Long, List<HistoryView>> loadHistoriesByOrder(Collection<Long> orderIds) {
        if (orderIds.isEmpty()) return Map.of();
        List<OrderHistory> entries = historyRepo.findByRepairOrderIdInOrderByCreatedAtAsc(orderIds);
        if (entries.isEmpty()) return Map.of();
        Map<Long, User> actors = mapById(
                userRepo.findAllById(entries.stream().map(OrderHistory::getChangedBy).collect(Collectors.toSet())),
                User::getId);
        return entries.stream().collect(Collectors.groupingBy(
                OrderHistory::getRepairOrderId,
                Collectors.mapping(e -> {
                    User u = actors.get(e.getChangedBy());
                    return new HistoryView(e, u != null ? u.getFullName() : ("Người dùng #" + e.getChangedBy()));
                }, Collectors.toList())
        ));
    }

    private static String resolveTechName(Long techId, Map<Long, User> users, String defaultLabel) {
        if (techId == null) return defaultLabel;
        User u = users.get(techId);
        return u != null ? u.getFullName() : ("NV #" + techId);
    }

    private static <T> Map<Long, T> mapById(List<T> items, Function<T, Long> idGetter) {
        return items.stream().collect(Collectors.toMap(idGetter, Function.identity()));
    }

    private static String formatCustomer(User u, Long id) {
        if (u == null) return "Khách #" + id;
        return u.getPhone() != null && !u.getPhone().isBlank()
                ? u.getFullName() + " (" + u.getPhone() + ")"
                : u.getFullName() + " (" + u.getEmail() + ")";
    }

    private static String formatDevice(Device d, Long id) {
        if (d == null) return "Thiết bị #" + id;
        return d.getModel() != null && !d.getModel().isBlank()
                ? d.getDeviceName() + " - " + d.getModel()
                : d.getDeviceName();
    }

    private static String formatDeviceFull(Device d, Long id) {
        if (d == null) return "Thiết bị #" + id;
        StringBuilder sb = new StringBuilder(d.getDeviceName());
        if (d.getModel() != null && !d.getModel().isBlank()) sb.append(" - ").append(d.getModel());
        if (d.getSerialNumber() != null && !d.getSerialNumber().isBlank()) sb.append(" [SN: ").append(d.getSerialNumber()).append("]");
        return sb.toString();
    }

    private static String formatServices(Booking b, Map<Long, Service> services) {
        return b.getServiceIds().stream()
                .map(id -> {
                    Service s = services.get(id);
                    return s != null ? s.getName() : ("Dịch vụ #" + id);
                })
                .collect(Collectors.joining(", "));
    }
}
