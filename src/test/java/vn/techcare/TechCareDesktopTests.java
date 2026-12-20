package vn.techcare;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingForm;
import vn.techcare.booking.BookingRepository;
import vn.techcare.booking.BookingService;
import vn.techcare.booking.BookingStatus;
import vn.techcare.booking.BookingWorkflowService;
import vn.techcare.catalog.Service;
import vn.techcare.catalog.ServiceRepository;
import vn.techcare.device.Device;
import vn.techcare.device.DeviceRepository;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentRepository;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.repair.DiagnosisForm;
import vn.techcare.repair.OrderHistory;
import vn.techcare.repair.OrderHistoryRepository;
import vn.techcare.repair.QuoteStatus;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairOrderRepository;
import vn.techcare.repair.RepairService;
import vn.techcare.repair.RepairStatus;
import javafx.application.Platform;
import vn.techcare.ui.DateTimeInputControl;
import vn.techcare.ui.ServiceSelectControl;
import vn.techcare.ui.TechCareFacade;
import vn.techcare.ui.TechCareFacade.StaffBookingView;
import vn.techcare.ui.UiKit;
import vn.techcare.user.ChangePasswordForm;
import vn.techcare.user.RegistrationForm;
import vn.techcare.user.Role;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;
import vn.techcare.user.UserService;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TechCareDesktopTests {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void authenticateVerifiesPasswordAndActiveState() {
        UserRepository repo = mock(UserRepository.class);
        UserService service = new UserService(repo, encoder);

        User activeCustomer = new User("Nguyễn Văn A", "a@techcare.vn", encoder.encode("secret123"), "0901234567", Role.CUSTOMER);
        when(repo.findByEmail("a@techcare.vn")).thenReturn(Optional.of(activeCustomer));

        User loggedIn = service.authenticate("  A@TechCare.vn ", "secret123");
        assertSame(activeCustomer, loggedIn);

        IllegalArgumentException wrongPwdEx = assertThrows(IllegalArgumentException.class,
                () -> service.authenticate("a@techcare.vn", "wrongpass"));
        assertTrue(wrongPwdEx.getMessage().contains("chưa đúng"));

        activeCustomer.deactivate();
        IllegalArgumentException lockedEx = assertThrows(IllegalArgumentException.class,
                () -> service.authenticate("a@techcare.vn", "secret123"));
        assertTrue(lockedEx.getMessage().contains("vô hiệu hóa"));
    }

    @Test
    void changePasswordChecksCurrentMatchConfirmAndUpdatesHash() {
        UserRepository repo = mock(UserRepository.class);
        UserService service = new UserService(repo, encoder);

        User staff = new User("Trần Kỹ Thuật", "staff@techcare.vn", encoder.encode("oldPass123"), null, Role.STAFF);
        when(repo.findByEmail("staff@techcare.vn")).thenReturn(Optional.of(staff));

        ChangePasswordForm wrongOld = new ChangePasswordForm();
        wrongOld.setCurrentPassword("wrongOld12");
        wrongOld.setNewPassword("newPass123");
        wrongOld.setConfirmPassword("newPass123");
        IllegalArgumentException wrongOldEx = assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("staff@techcare.vn", wrongOld));
        assertTrue(wrongOldEx.getMessage().contains("Mật khẩu hiện tại"));

        ChangePasswordForm mismatch = new ChangePasswordForm();
        mismatch.setCurrentPassword("oldPass123");
        mismatch.setNewPassword("newPass123");
        mismatch.setConfirmPassword("different123");
        IllegalArgumentException mismatchEx = assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("staff@techcare.vn", mismatch));
        assertTrue(mismatchEx.getMessage().contains("không khớp"));

        ChangePasswordForm sameAsOld = new ChangePasswordForm();
        sameAsOld.setCurrentPassword("oldPass123");
        sameAsOld.setNewPassword("oldPass123");
        sameAsOld.setConfirmPassword("oldPass123");
        IllegalArgumentException sameEx = assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("staff@techcare.vn", sameAsOld));
        assertTrue(sameEx.getMessage().contains("khác mật khẩu"));

        ChangePasswordForm valid = new ChangePasswordForm();
        valid.setCurrentPassword("oldPass123");
        valid.setNewPassword("newPass456");
        valid.setConfirmPassword("newPass456");
        service.changePassword("staff@techcare.vn", valid);

        assertSame(staff, service.authenticate("staff@techcare.vn", "newPass456"));
    }

    @Test
    void customerCanEditAndDeletePendingBookingWithInlineDevice() {
        BookingRepository bookings = mock(BookingRepository.class);
        UserRepository users = mock(UserRepository.class);
        DeviceRepository devices = mock(DeviceRepository.class);
        ServiceRepository services = mock(ServiceRepository.class);
        BookingService bookingService = new BookingService(bookings, users, devices, services);

        User customer = mock(User.class);
        when(customer.getId()).thenReturn(2L);
        when(customer.isActive()).thenReturn(true);
        when(users.findByEmail("khach@techcare.vn")).thenReturn(Optional.of(customer));
        when(services.findAllById(any())).thenReturn(List.of(new Service("Vệ sinh", null, new BigDecimal("100000"))));

        Device device = new Device(2L, "Dell XPS", "9310", "SN1");
        Booking pending = new Booking(2L, 5L, 3L, LocalDateTime.now().plusDays(1), "Quạt kêu to");
        when(bookings.findByIdAndCustomerIdForUpdate(10L, 2L)).thenReturn(Optional.of(pending));
        when(bookings.countByDeviceId(5L)).thenReturn(1L);
        when(devices.findByIdAndCustomerId(5L, 2L)).thenReturn(Optional.of(device));

        BookingForm editForm = new BookingForm();
        editForm.setDeviceName("Dell XPS 13");
        editForm.setModel("9320");
        editForm.setSerialNumber("SN2");
        editForm.setServiceIds(List.of(3L));
        editForm.setRequestedAt(LocalDateTime.now().plusDays(2));
        editForm.setFaultDescription("Nóng máy và quạt kêu to");

        bookingService.updateForCustomer("khach@techcare.vn", 10L, editForm);
        assertEquals("Dell XPS 13", device.getDeviceName());
        assertEquals("Nóng máy và quạt kêu to", pending.getFaultDescription());

        when(bookings.existsByDeviceId(5L)).thenReturn(false);
        bookingService.deleteForCustomer("khach@techcare.vn", 10L);
        verify(bookings).delete(pending);
        verify(devices).deleteById(5L);

        pending.decide(BookingStatus.CONFIRMED, null, 3L, LocalDateTime.now());
        IllegalArgumentException confirmedEditEx = assertThrows(IllegalArgumentException.class,
                () -> bookingService.updateForCustomer("khach@techcare.vn", 10L, editForm));
        assertTrue(confirmedEditEx.getMessage().contains("chưa được duyệt"));
        IllegalArgumentException confirmedDeleteEx = assertThrows(IllegalArgumentException.class,
                () -> bookingService.deleteForCustomer("khach@techcare.vn", 10L));
        assertTrue(confirmedDeleteEx.getMessage().contains("chưa được duyệt"));
    }

    @Test
    void incomingClaimCreatesAssignedOrderAndBlocksStaffFromRejecting() {
        BookingRepository bookings = mock(BookingRepository.class);
        UserRepository users = mock(UserRepository.class);
        RepairOrderRepository orders = mock(RepairOrderRepository.class);
        OrderHistoryRepository history = mock(OrderHistoryRepository.class);
        BookingWorkflowService workflow = new BookingWorkflowService(bookings, users, orders, history);

        User staff = mock(User.class);
        when(staff.getId()).thenReturn(3L);
        when(staff.isActive()).thenReturn(true);
        when(staff.getRole()).thenReturn(Role.STAFF);
        when(users.findByEmail("ktv@techcare.vn")).thenReturn(Optional.of(staff));

        User admin = mock(User.class);
        when(admin.getId()).thenReturn(1L);
        when(admin.isActive()).thenReturn(true);
        when(admin.getRole()).thenReturn(Role.ADMIN);
        when(users.findByEmail("admin@techcare.vn")).thenReturn(Optional.of(admin));

        Booking pending = new Booking(2L, 5L, 1L, LocalDateTime.now().plusDays(1), "Không lên nguồn");
        when(bookings.findByIdForUpdate(100L)).thenReturn(Optional.of(pending));
        when(orders.save(any(RepairOrder.class))).thenAnswer(inv -> {
            RepairOrder saved = inv.getArgument(0);
            assertEquals(3L, saved.getTechnicianId());
            return saved;
        });

        IllegalArgumentException staffRejectEx = assertThrows(IllegalArgumentException.class,
                () -> workflow.rejectIncomingByAdmin(100L, "ktv@techcare.vn", "Không nhận"));
        assertTrue(staffRejectEx.getMessage().contains("Quản trị viên"));

        workflow.claimIncoming(100L, "ktv@techcare.vn");
        assertEquals(BookingStatus.CONFIRMED, pending.getStatus());

        Booking pending2 = new Booking(2L, 6L, 1L, LocalDateTime.now().plusDays(2), "Lỗi phím");
        when(bookings.findByIdForUpdate(101L)).thenReturn(Optional.of(pending2));
        workflow.rejectIncomingByAdmin(101L, "admin@techcare.vn", "Cửa hàng tạm nghỉ ngày này");
        assertEquals(BookingStatus.CANCELLED, pending2.getStatus());
    }

    @Test
    void claimedOrdersAreIsolatedPerTechnicianWhileAdminCanAccessAll() {
        RepairOrderRepository orders = mock(RepairOrderRepository.class);
        BookingRepository bookings = mock(BookingRepository.class);
        OrderHistoryRepository history = mock(OrderHistoryRepository.class);
        PaymentRepository payments = mock(PaymentRepository.class);
        UserRepository users = mock(UserRepository.class);
        DeviceRepository devices = mock(DeviceRepository.class);
        ServiceRepository services = mock(ServiceRepository.class);

        RepairService repairService = new RepairService(orders, bookings, history, payments, users, devices, services);

        User ktv1 = mock(User.class);
        when(ktv1.getId()).thenReturn(3L);
        when(ktv1.isActive()).thenReturn(true);
        when(ktv1.getRole()).thenReturn(Role.STAFF);
        when(users.findByEmail("ktv1@techcare.vn")).thenReturn(Optional.of(ktv1));

        User ktv2 = mock(User.class);
        when(ktv2.getId()).thenReturn(4L);
        when(ktv2.isActive()).thenReturn(true);
        when(ktv2.getRole()).thenReturn(Role.STAFF);
        when(users.findByEmail("ktv2@techcare.vn")).thenReturn(Optional.of(ktv2));

        User admin = mock(User.class);
        when(admin.getId()).thenReturn(1L);
        when(admin.isActive()).thenReturn(true);
        when(admin.getRole()).thenReturn(Role.ADMIN);
        when(users.findByEmail("admin@techcare.vn")).thenReturn(Optional.of(admin));

        RepairOrder ownedByKtv1 = new RepairOrder(10L);
        ownedByKtv1.setTechnicianId(3L);
        when(orders.findByTechnicianIdOrderByCreatedAtDesc(3L)).thenReturn(List.of(ownedByKtv1));
        when(orders.findById(50L)).thenReturn(Optional.of(ownedByKtv1));
        when(orders.findByIdForUpdate(50L)).thenReturn(Optional.of(ownedByKtv1));

        assertEquals(1, repairService.listClaimedByActor("ktv1@techcare.vn").size());

        IllegalArgumentException otherStaffReadEx = assertThrows(IllegalArgumentException.class,
                () -> repairService.getForStaff("ktv2@techcare.vn", 50L));
        assertTrue(otherStaffReadEx.getMessage().contains("đã nhận đơn"));

        DiagnosisForm diag = new DiagnosisForm();
        diag.setDiagnosis("Hỏng SSD");
        diag.setRepairNote("Thay SSD NVMe 512GB");
        diag.setEstimatedCost(new BigDecimal("1200000"));
        IllegalArgumentException otherStaffDiagEx = assertThrows(IllegalArgumentException.class,
                () -> repairService.updateDiagnosis(50L, "ktv2@techcare.vn", diag));
        assertTrue(otherStaffDiagEx.getMessage().contains("đã nhận đơn"));

        assertSame(ownedByKtv1, repairService.getForStaff("admin@techcare.vn", 50L));

        repairService.updateDiagnosis(50L, "ktv1@techcare.vn", diag);
        assertEquals(QuoteStatus.PENDING, ownedByKtv1.getQuoteStatus());
    }

    @Test
    void adminDeleteRemovesPaymentHistoryOrderBookingAndOrphanDevice() {
        RepairOrderRepository orders = mock(RepairOrderRepository.class);
        BookingRepository bookings = mock(BookingRepository.class);
        OrderHistoryRepository history = mock(OrderHistoryRepository.class);
        PaymentRepository payments = mock(PaymentRepository.class);
        UserRepository users = mock(UserRepository.class);
        DeviceRepository devices = mock(DeviceRepository.class);
        ServiceRepository services = mock(ServiceRepository.class);

        RepairService repairService = new RepairService(orders, bookings, history, payments, users, devices, services);

        User admin = mock(User.class);
        when(admin.isActive()).thenReturn(true);
        when(admin.getRole()).thenReturn(Role.ADMIN);
        when(users.findByEmail("admin@techcare.vn")).thenReturn(Optional.of(admin));

        Booking booking = new Booking(2L, 8L, 1L, LocalDateTime.now(), "Hỏng main");
        RepairOrder order = mock(RepairOrder.class);
        when(order.getId()).thenReturn(15L);
        Payment payment = new Payment(15L, new BigDecimal("500000"), PaymentMethod.CASH, PaymentStatus.PAID);

        when(bookings.findByIdForUpdate(20L)).thenReturn(Optional.of(booking));
        when(orders.findByBookingId(20L)).thenReturn(Optional.of(order));
        when(payments.findByRepairOrderId(15L)).thenReturn(Optional.of(payment));
        when(bookings.existsByDeviceId(8L)).thenReturn(false);

        repairService.deleteFullByAdmin(20L, "admin@techcare.vn");

        verify(payments).delete(payment);
        verify(history).deleteByRepairOrderId(15L);
        verify(orders).delete(any(RepairOrder.class));
        verify(bookings).delete(booking);
        verify(devices).deleteById(8L);
    }

    @Test
    void dateTimeInputControlParses24HourBoxesAndRejectsInvalidDates() {
        ensureFxToolkit();
        DateTimeInputControl control = new DateTimeInputControl();
        control.setFields("25", "12", "2026", "14", "30");
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 30), control.toLocalDateTime());

        control.setFields("31", "02", "2026", "09", "00");
        IllegalArgumentException invalidCalendarEx = assertThrows(IllegalArgumentException.class, control::toLocalDateTime);
        assertTrue(invalidCalendarEx.getMessage().contains("31/02/2026"));

        control.setFields("10", "10", "2026", "24", "00");
        IllegalArgumentException invalidHourEx = assertThrows(IllegalArgumentException.class, control::toLocalDateTime);
        assertTrue(invalidHourEx.getMessage().contains("00 đến 23"));

        control.setFields("10", "10", "2026", "10", "60");
        IllegalArgumentException invalidMinuteEx = assertThrows(IllegalArgumentException.class, control::toLocalDateTime);
        assertTrue(invalidMinuteEx.getMessage().contains("00 đến 59"));

        control.setFields("", "10", "2026", "10", "00");
        IllegalArgumentException emptyEx = assertThrows(IllegalArgumentException.class, control::toLocalDateTime);
        assertTrue(emptyEx.getMessage().contains("đầy đủ"));
    }

    @Test
    void facadeEnforcesVietnameseBeanValidationWith8CharPassword() {
        TechCareFacade facade = new TechCareFacade(validator, null, null, null, null, null,
                null, null, null, null, null, null, null);

        RegistrationForm invalid = new RegistrationForm();
        invalid.setFullName("");
        invalid.setEmail("not-an-email");
        invalid.setPassword("1234567");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> facade.validate(invalid));
        assertTrue(ex.getMessage().contains("Họ tên không được để trống."));
        assertTrue(ex.getMessage().contains("Email không hợp lệ."));
        assertTrue(ex.getMessage().contains("Mật khẩu từ 8 đến 72 ký tự."));
    }

    @Test
    void uiKitHandlesContactServicePriceMoneyAndDateTime() {
        assertEquals(BigDecimal.ZERO, UiKit.parseServicePrice("Liên hệ"));
        assertEquals(BigDecimal.ZERO, UiKit.parseServicePrice("lien he"));
        assertEquals("Liên hệ", UiKit.formatServicePrice(BigDecimal.ZERO));
        assertEquals("150.000 ₫", UiKit.formatServicePrice(new BigDecimal("150000")));

        assertEquals(new BigDecimal("250000"), UiKit.parseMoney("250.000 ₫", "giá"));
        assertEquals("250.000 ₫", UiKit.formatMoney(new BigDecimal("250000")));

        LocalDateTime dt = LocalDateTime.of(2026, 12, 25, 9, 30);
        assertEquals("25/12/2026 09:30", UiKit.formatDateTime(dt));
    }

    @Test
    void serviceSelectControlAllowsMultiSelectionWithHighlightedRows() throws Exception {
        ensureFxToolkit();
        Service s1 = serviceWithId(1L, "Vệ sinh laptop", new BigDecimal("150000"), "Làm sạch bụi");
        Service s2 = serviceWithId(2L, "Kiểm tra phần cứng", BigDecimal.ZERO, null);

        ServiceSelectControl control = new ServiceSelectControl(List.of(s1, s2));
        control.toggleAt(0);
        control.toggleAt(1);

        assertEquals(List.of(1L, 2L), control.getSelectedServiceIds());
        assertTrue(control.isRowSelected(0));
        assertTrue(control.isRowSelected(1));
        assertTrue(control.rowHasSelectedStyle(0));
        assertTrue(control.rowHasSelectedStyle(1));
        assertTrue(control.summaryText().contains("Đã chọn 2 dịch vụ"));

        control.toggleAt(0);
        assertEquals(List.of(2L), control.getSelectedServiceIds());
        assertFalse(control.isRowSelected(0));
        assertFalse(control.rowHasSelectedStyle(0));
        assertTrue(control.isRowSelected(1));
    }

    @Test
    void allFxmlViewsAndCssLoadCleanly() {
        ensureFxToolkit();
        assertTrue(UiKit.class.getResource(UiKit.STYLESHEET_PATH) != null);
        List<String> fxmlPaths = List.of(
                "/fxml/TechCareMain.fxml",
                "/fxml/GuestAuthView.fxml",
                "/fxml/CatalogView.fxml",
                "/fxml/CustomerBookingsView.fxml",
                "/fxml/BookingDialog.fxml",
                "/fxml/ProfileView.fxml",
                "/fxml/StaffWorkspaceView.fxml",
                "/fxml/StaffBookingsView.fxml",
                "/fxml/StaffRepairOrdersView.fxml",
                "/fxml/AdminView.fxml",
                "/fxml/AdminOrdersView.fxml",
                "/fxml/AdminOrderEditDialog.fxml",
                "/fxml/AdminCreateUserDialog.fxml"
        );
        for (String path : fxmlPaths) {
            UiKit.LoadedView<Object> loaded = UiKit.loadFxml(path);
            assertTrue(loaded.root() != null, "Missing root for " + path);
            assertTrue(loaded.controller() != null, "Missing controller for " + path);
        }
    }

    private static void ensureFxToolkit() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
            // Toolkit already initialized in this JVM
        }
    }

    @Test
    void bookingStoresMultipleServicesWithoutPollutingFaultDescription() {
        Booking multi = new Booking(2L, 5L, List.of(2L, 3L, 5L),
                LocalDateTime.now().plusDays(1), "Máy nóng và cần nâng cấp");

        assertEquals(2L, multi.getServiceId());
        assertEquals(List.of(2L, 3L, 5L), multi.getServiceIds());
        assertEquals("Máy nóng và cần nâng cấp", multi.getFaultDescription());
    }

    @Test
    void incomingBookingsHistoryShowsTechnicianAndLocksClaimedOrders() throws Exception {
        BookingRepository bookings = mock(BookingRepository.class);
        UserRepository users = mock(UserRepository.class);
        DeviceRepository devices = mock(DeviceRepository.class);
        ServiceRepository services = mock(ServiceRepository.class);
        RepairOrderRepository orders = mock(RepairOrderRepository.class);

        Booking pending = bookingWithId(101L, 2L, 10L, 1L, BookingStatus.PENDING);
        Booking claimed = bookingWithId(102L, 2L, 11L, 1L, BookingStatus.CONFIRMED);
        when(bookings.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(claimed, pending));

        when(devices.findAllById(any())).thenReturn(List.of(
                deviceWithId(10L, "MacBook Pro"),
                deviceWithId(11L, "ThinkPad X1")
        ));
        when(services.findAllById(any())).thenReturn(List.of(
                serviceWithId(1L, "Vệ sinh laptop", new BigDecimal("150000"), null)
        ));

        RepairOrder claimedOrder = new RepairOrder(102L);
        claimedOrder.setTechnicianId(3L);
        when(orders.findByBookingIdIn(any())).thenReturn(List.of(claimedOrder));

        User tech1 = mock(User.class);
        when(tech1.getId()).thenReturn(3L);
        when(tech1.getFullName()).thenReturn("Nhân viên 1");
        when(users.findAllById(any())).thenReturn(List.of(tech1));

        TechCareFacade facade = new TechCareFacade(validator, null, null, null, null, null,
                users, devices, services, bookings, orders, null, null);

        List<StaffBookingView> feed = facade.incomingBookings();
        assertEquals(2, feed.size());

        StaffBookingView claimedView = feed.get(0);
        assertFalse(claimedView.claimable());
        assertEquals("Nhân viên 1", claimedView.technicianName());

        StaffBookingView pendingView = feed.get(1);
        assertTrue(pendingView.claimable());
        assertEquals(null, pendingView.technicianName());
    }

    private static Service serviceWithId(Long id, String name, BigDecimal price, String desc) throws Exception {
        Service s = new Service(name, desc, price);
        setField(s, "id", id);
        return s;
    }

    private static Device deviceWithId(Long id, String name) throws Exception {
        Device d = new Device(2L, name, null, null);
        setField(d, "id", id);
        return d;
    }

    private static Booking bookingWithId(Long id, Long customerId, Long deviceId, Long serviceId, BookingStatus status)
            throws Exception {
        Booking b = new Booking(customerId, deviceId, serviceId, LocalDateTime.now().plusDays(1), "Lỗi máy");
        setField(b, "id", id);
        if (status != BookingStatus.PENDING) {
            b.decide(status, null, 3L, LocalDateTime.now());
        }
        return b;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Test
    void serviceCanDeactivateAndReactivate() {
        Service svc = new Service("Vệ sinh máy", null, new BigDecimal("150000"));
        assertTrue(svc.isActive());
        svc.deactivate();
        assertFalse(svc.isActive());
        svc.activate();
        assertTrue(svc.isActive());
    }

    @Test
    void facadeBatchLoadsPaymentsAndHistoriesForClaimedOrders() throws Exception {
        BookingRepository bookings = mock(BookingRepository.class);
        UserRepository users = mock(UserRepository.class);
        DeviceRepository devices = mock(DeviceRepository.class);
        ServiceRepository services = mock(ServiceRepository.class);
        OrderHistoryRepository historyRepo = mock(OrderHistoryRepository.class);
        PaymentRepository paymentRepo = mock(PaymentRepository.class);
        RepairService repairService = mock(RepairService.class);

        Booking b = bookingWithId(102L, 2L, 11L, 1L, BookingStatus.CONFIRMED);
        RepairOrder order = new RepairOrder(102L);
        setField(order, "id", 50L);
        order.setTechnicianId(3L);

        when(repairService.listClaimedByActor("staff@techcare.vn")).thenReturn(List.of(order));
        when(bookings.findAllById(any())).thenReturn(List.of(b));
        when(devices.findAllById(any())).thenReturn(List.of(deviceWithId(11L, "ThinkPad X1")));
        when(services.findAllById(any())).thenReturn(List.of(serviceWithId(1L, "Vệ sinh", new BigDecimal("150000"), null)));

        User tech = mock(User.class);
        when(tech.getId()).thenReturn(3L);
        when(tech.getFullName()).thenReturn("Nhân viên 1");
        when(users.findAllById(any())).thenReturn(List.of(tech));

        Payment payment = new Payment(50L, new BigDecimal("150000"), PaymentMethod.CASH, PaymentStatus.PAID);
        when(paymentRepo.findByRepairOrderIdIn(any())).thenReturn(List.of(payment));

        OrderHistory entry = new OrderHistory(50L, 3L, null, RepairStatus.CONFIRMED, "Nhận đơn");
        setField(entry, "createdAt", LocalDateTime.now());
        when(historyRepo.findByRepairOrderIdInOrderByCreatedAtAsc(any())).thenReturn(List.of(entry));

        TechCareFacade facade = new TechCareFacade(validator, null, null, null, null, repairService,
                users, devices, services, bookings, null, historyRepo, paymentRepo);

        var result = facade.claimedOrders("staff@techcare.vn");
        assertEquals(1, result.size());
        assertSame(payment, result.get(0).payment());
        assertEquals(1, result.get(0).history().size());
        assertEquals("Nhân viên 1", result.get(0).history().get(0).actorName());
    }
}
