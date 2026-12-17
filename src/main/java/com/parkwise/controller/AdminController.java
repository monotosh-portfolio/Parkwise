package com.parkwise.controller;

import com.parkwise.entity.AppUser;
import com.parkwise.entity.Booking;
import com.parkwise.entity.ParkingSlot;
import com.parkwise.entity.Payment;
import com.parkwise.entity.Vehicle;
import com.parkwise.exception.ParkingException;
import com.parkwise.model.BookingStatus;
import com.parkwise.model.Role;
import com.parkwise.model.SlotStatus;
import com.parkwise.model.Tariff;
import com.parkwise.model.VehicleType;
import com.parkwise.repository.AppUserRepository;
import com.parkwise.repository.BookingRepository;
import com.parkwise.repository.ParkingSlotRepository;
import com.parkwise.repository.PaymentRepository;
import com.parkwise.repository.VehicleRepository;
import com.parkwise.service.ParkingService;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
  private final AppUserRepository users;
  private final ParkingSlotRepository slots;
  private final BookingRepository bookings;
  private final VehicleRepository vehicles;
  private final PaymentRepository payments;
  private final ParkingService parking;
  private final PasswordEncoder encoder;

  public AdminController(
      AppUserRepository users,
      ParkingSlotRepository slots,
      BookingRepository bookings,
      VehicleRepository vehicles,
      PaymentRepository payments,
      ParkingService parking,
      PasswordEncoder encoder) {
    this.users = users;
    this.slots = slots;
    this.bookings = bookings;
    this.vehicles = vehicles;
    this.payments = payments;
    this.parking = parking;
    this.encoder = encoder;
  }

  private void populateAdminMetrics(Model m) {
    List<ParkingSlot> slotList = slots.findByActiveTrueOrderByCode();
    List<Booking> allBookings = bookings.findAllByOrderByIdDesc();
    List<AppUser> allUsers = users.findAllByOrderByIdDesc();
    List<Payment> allPayments = payments.findAllByOrderByIdDesc();

    long total = slotList.size();
    long available = slotList.stream().filter(s -> s.getStatus() == SlotStatus.AVAILABLE).count();
    long reserved = slotList.stream().filter(s -> s.getStatus() == SlotStatus.RESERVED).count();
    long occupied = slotList.stream().filter(s -> s.getStatus() == SlotStatus.OCCUPIED).count();
    long occupancyRate = total == 0 ? 0 : Math.round(((reserved + occupied) * 100.0) / total);

    int revenue = allPayments.stream().filter(Payment::isPaid).mapToInt(Payment::getAmount).sum();
    int pendingRevenue = allPayments.stream().filter(p -> !p.isPaid()).mapToInt(Payment::getAmount).sum();
    long customerCount = allUsers.stream().filter(u -> u.getRole() == Role.USER).count();
    long activeBookingsCount = allBookings.stream()
        .filter(b -> b.getStatus() == BookingStatus.RESERVED || b.getStatus() == BookingStatus.PARKED)
        .count();

    m.addAttribute("slots", slotList);
    m.addAttribute("total", total);
    m.addAttribute("available", available);
    m.addAttribute("reserved", reserved);
    m.addAttribute("occupied", occupied);
    m.addAttribute("occupancyRate", occupancyRate);
    m.addAttribute("revenue", revenue);
    m.addAttribute("pendingRevenue", pendingRevenue);
    m.addAttribute("customerCount", customerCount);
    m.addAttribute("activeBookingsCount", activeBookingsCount);
    m.addAttribute("totalBookingsCount", allBookings.size());
  }

  @GetMapping
  String dashboard(Model m) {
    populateAdminMetrics(m);
    List<Booking> allBookings = bookings.findAllByOrderByIdDesc();
    List<AppUser> customers = users.findByRoleOrderByIdDesc(Role.USER);
    m.addAttribute("bookings", allBookings.stream().limit(10).toList());
    m.addAttribute("allBookings", allBookings);
    m.addAttribute("customers", customers);
    return "admin";
  }

  @GetMapping("/slots")
  String slotsPage(
      @RequestParam(name = "type", required = false) String typeFilter,
      @RequestParam(name = "status", required = false) String statusFilter,
      @RequestParam(name = "q", required = false) String query,
      Model m) {
    populateAdminMetrics(m);
    @SuppressWarnings("unchecked")
    List<ParkingSlot> allSlots = (List<ParkingSlot>) m.getAttribute("slots");
    String q = query == null ? "" : query.trim().toLowerCase();
    List<ParkingSlot> filtered = allSlots.stream()
        .filter(s -> typeFilter == null || typeFilter.isBlank() || s.getType().name().equalsIgnoreCase(typeFilter))
        .filter(s -> statusFilter == null || statusFilter.isBlank() || s.getStatus().name().equalsIgnoreCase(statusFilter))
        .filter(s -> q.isEmpty() || s.getCode().toLowerCase().contains(q) || s.getZone().toLowerCase().contains(q))
        .toList();
    m.addAttribute("filteredSlots", filtered);
    m.addAttribute("selectedType", typeFilter == null ? "" : typeFilter);
    m.addAttribute("selectedStatus", statusFilter == null ? "" : statusFilter);
    m.addAttribute("query", query == null ? "" : query);
    return "admin-slots";
  }

  @PostMapping("/slot")
  String saveSlot(
      @RequestParam(name = "id", required = false) Long id,
      @RequestParam("code") String code,
      @RequestParam("type") VehicleType type,
      @RequestParam(name = "zone", required = false) String zone,
      RedirectAttributes ra) {
    parking.saveSlot(id, code, type, zone);
    ra.addFlashAttribute("success", id == null ? "New parking slot added." : "Parking slot updated.");
    return "redirect:/admin/slots";
  }

  @PostMapping("/slot/{id}/delete")
  String deleteSlot(@PathVariable("id") Long id, RedirectAttributes ra) {
    parking.deleteSlot(id);
    ra.addFlashAttribute("success", "Parking slot removed.");
    return "redirect:/admin/slots";
  }

  @PostMapping("/entry")
  String directEntry(
      @RequestParam("userId") Long userId,
      @RequestParam("slotId") Long slotId,
      @RequestParam("type") VehicleType type,
      @RequestParam("number") String number,
      @RequestParam(name = "modelName", required = false) String modelName,
      @RequestParam(name = "notes", required = false) String notes,
      HttpServletRequest req,
      RedirectAttributes ra) {
    AppUser customer = users.findById(userId)
        .filter(AppUser::isEnabled)
        .orElseThrow(() -> new ParkingException("Selected customer account is unavailable."));
    Booking b = parking.directEntry(customer, slotId, type, number, modelName, notes);
    ra.addFlashAttribute("success",
        "Vehicle " + b.getVehicle().getNumber() + " checked directly into slot " + b.getSlot().getCode() + ".");
    return "redirect:" + WebController.safeReturnPath(req, "/admin");
  }

  @GetMapping("/bookings")
  String bookingsPage(
      @RequestParam(name = "status", required = false) String statusFilter,
      @RequestParam(name = "type", required = false) String typeFilter,
      @RequestParam(name = "q", required = false) String query,
      Model m) {
    populateAdminMetrics(m);
    String q = query == null ? "" : query.trim().toLowerCase();
    List<Booking> filtered = bookings.findAllByOrderByIdDesc().stream()
        .filter(b -> statusFilter == null || statusFilter.isBlank() || b.getStatus().name().equalsIgnoreCase(statusFilter))
        .filter(b -> typeFilter == null || typeFilter.isBlank() || b.getVehicle().getType().name().equalsIgnoreCase(typeFilter))
        .filter(b -> q.isEmpty()
            || b.getVehicle().getNumber().toLowerCase().contains(q)
            || b.getVehicle().getUser().getName().toLowerCase().contains(q)
            || b.getVehicle().getUser().getEmail().toLowerCase().contains(q)
            || b.getSlot().displayCode().toLowerCase().contains(q))
        .toList();
    m.addAttribute("bookings", filtered);
    m.addAttribute("customers", users.findByRoleOrderByIdDesc(Role.USER));
    m.addAttribute("selectedStatus", statusFilter == null ? "" : statusFilter);
    m.addAttribute("selectedType", typeFilter == null ? "" : typeFilter);
    m.addAttribute("query", query == null ? "" : query);
    return "admin-bookings";
  }

  @PostMapping("/booking/{id}/{action}")
  String manageBooking(
      @PathVariable("id") Long id,
      @PathVariable("action") String action,
      @RequestParam(name = "paymentMethod", required = false) String paymentMethod,
      HttpServletRequest req,
      RedirectAttributes ra) {
    parking.act(id, action, null, paymentMethod);
    ra.addFlashAttribute("success", WebController.actionMessage(action));
    return "redirect:" + WebController.safeReturnPath(req, "/admin/bookings");
  }

  @GetMapping("/payments")
  String paymentsPage(
      @RequestParam(name = "status", required = false) String statusFilter,
      @RequestParam(name = "q", required = false) String query,
      Model m) {
    populateAdminMetrics(m);
    String q = query == null ? "" : query.trim().toLowerCase();
    List<Payment> allPayments = payments.findAllByOrderByIdDesc();
    List<Payment> filtered = allPayments.stream()
        .filter(p -> statusFilter == null || statusFilter.isBlank()
            || ("PAID".equalsIgnoreCase(statusFilter) && p.isPaid())
            || ("PENDING".equalsIgnoreCase(statusFilter) && !p.isPaid()))
        .filter(p -> q.isEmpty()
            || p.getBooking().getVehicle().getNumber().toLowerCase().contains(q)
            || p.getBooking().getVehicle().getUser().getName().toLowerCase().contains(q)
            || (p.getTransactionRef() != null && p.getTransactionRef().toLowerCase().contains(q)))
        .toList();

    m.addAttribute("payments", filtered);
    m.addAttribute("paidCount", allPayments.stream().filter(Payment::isPaid).count());
    m.addAttribute("pendingCount", allPayments.stream().filter(p -> !p.isPaid()).count());
    m.addAttribute("selectedStatus", statusFilter == null ? "" : statusFilter);
    m.addAttribute("query", query == null ? "" : query);
    return "admin-payments";
  }

  @GetMapping("/customers")
  String customersPage(@RequestParam(name = "q", required = false) String query, Model m) {
    populateAdminMetrics(m);
    String q = query == null ? "" : query.trim().toLowerCase();
    List<AppUser> allUsers = users.findAllByOrderByIdDesc().stream()
        .filter(u -> q.isEmpty()
            || u.getName().toLowerCase().contains(q)
            || u.getEmail().toLowerCase().contains(q)
            || (u.getPhone() != null && u.getPhone().contains(q)))
        .toList();

    List<Booking> allBookings = bookings.findAllByOrderByIdDesc();
    Map<Long, Long> bookingCounts = new LinkedHashMap<>();
    Map<Long, Integer> spentTotals = new LinkedHashMap<>();
    for (AppUser u : allUsers) {
      long bCount = allBookings.stream().filter(b -> b.getVehicle().getUser().getId().equals(u.getId())).count();
      int spent = allBookings.stream()
          .filter(b -> b.getVehicle().getUser().getId().equals(u.getId()))
          .filter(b -> b.getPayment() != null && b.getPayment().isPaid())
          .mapToInt(b -> b.getPayment().getAmount())
          .sum();
      bookingCounts.put(u.getId(), bCount);
      spentTotals.put(u.getId(), spent);
    }

    m.addAttribute("users", allUsers);
    m.addAttribute("bookingCounts", bookingCounts);
    m.addAttribute("spentTotals", spentTotals);
    m.addAttribute("query", query == null ? "" : query);
    return "admin-customers";
  }

  @GetMapping("/customers/{id}")
  String customerDetail(@PathVariable("id") Long id, Model m) {
    populateAdminMetrics(m);
    AppUser customer = users.findById(id).orElseThrow(() -> new ParkingException("Customer not found."));
    List<Vehicle> customerVehicles = vehicles.findByUserOrderByIdDesc(customer);
    List<Booking> customerBookings = bookings.findByVehicleUserOrderByIdDesc(customer);
    int totalPaid = customerBookings.stream()
        .filter(b -> b.getPayment() != null && b.getPayment().isPaid())
        .mapToInt(b -> b.getPayment().getAmount())
        .sum();
    m.addAttribute("customer", customer);
    m.addAttribute("customerVehicles", customerVehicles);
    m.addAttribute("bookings", customerBookings);
    m.addAttribute("totalPaid", totalPaid);
    return "admin-customer-detail";
  }

  @PostMapping("/user/{id}/toggle")
  String toggleUser(@PathVariable("id") Long id, HttpServletRequest req, RedirectAttributes ra) {
    AppUser u = users.findById(id).orElseThrow(() -> new ParkingException("User not found."));
    if (u.getRole() == Role.ADMIN) {
      throw new ParkingException("Admin accounts cannot be disabled.");
    }
    u.setEnabled(!u.isEnabled());
    users.save(u);
    ra.addFlashAttribute("success", u.getName() + " is now " + (u.isEnabled() ? "Active" : "Disabled") + ".");
    return "redirect:" + WebController.safeReturnPath(req, "/admin/customers");
  }

  @GetMapping("/reports")
  String reportsPage(Model m) {
    populateAdminMetrics(m);
    List<Booking> allBookings = bookings.findAllByOrderByIdDesc();
    List<ParkingSlot> slotList = slots.findByActiveTrueOrderByCode();

    Map<VehicleType, Long> slotCounts = new LinkedHashMap<>();
    Map<VehicleType, Long> bookingCountsByType = new LinkedHashMap<>();
    Map<VehicleType, Integer> revenueByType = new LinkedHashMap<>();

    for (VehicleType t : VehicleType.values()) {
      slotCounts.put(t, slotList.stream().filter(s -> s.getType() == t).count());
      bookingCountsByType.put(t, allBookings.stream().filter(b -> b.getVehicle().getType() == t).count());
      revenueByType.put(t, allBookings.stream()
          .filter(b -> b.getVehicle().getType() == t && b.getPayment() != null && b.getPayment().isPaid())
          .mapToInt(b -> b.getPayment().getAmount())
          .sum());
    }

    long completedCount = allBookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
    long cancelledCount = allBookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count();
    double avgMinutes = allBookings.stream()
        .filter(b -> b.getRecord() != null && b.getRecord().getExitTime() != null)
        .mapToLong(b -> b.getRecord().getDurationMinutes())
        .average()
        .orElse(0.0);

    m.addAttribute("bookings", allBookings);
    m.addAttribute("slotCounts", slotCounts);
    m.addAttribute("bookingCountsByType", bookingCountsByType);
    m.addAttribute("revenueByType", revenueByType);
    m.addAttribute("completedCount", completedCount);
    m.addAttribute("cancelledCount", cancelledCount);
    m.addAttribute("avgMinutes", Math.round(avgMinutes));
    m.addAttribute("tariffs", Map.of(
        VehicleType.BIKE, Tariff.of(VehicleType.BIKE).hourlyRate(),
        VehicleType.CAR, Tariff.of(VehicleType.CAR).hourlyRate(),
        VehicleType.SUV, Tariff.of(VehicleType.SUV).hourlyRate()));
    return "admin-reports";
  }

  @GetMapping("/profile")
  String adminProfile(Principal p, Model m) {
    populateAdminMetrics(m);
    AppUser admin = users.findByEmail(p.getName())
        .orElseThrow(() -> new ParkingException("Admin account not found."));
    m.addAttribute("user", admin);
    return "admin-profile";
  }

  @PostMapping("/profile")
  String updateAdminProfile(
      Principal p,
      @RequestParam("name") String name,
      @RequestParam("phone") String phone,
      @RequestParam(name = "password", defaultValue = "") String password,
      RedirectAttributes ra) {
    AppUser admin = users.findByEmail(p.getName())
        .orElseThrow(() -> new ParkingException("Admin account not found."));
    if (name == null || name.isBlank() || name.trim().length() < 2) {
      throw new ParkingException("Please enter your name (at least 2 characters).");
    }
    if (phone == null || !phone.trim().matches("\\d{10}")) {
      throw new ParkingException("Please enter a valid 10-digit phone number.");
    }
    admin.updateProfile(name.trim(), phone.trim());
    if (!password.isEmpty()) {
      if (password.length() < 8 || password.length() > 64) {
        throw new ParkingException("Password must be between 8 and 64 characters.");
      }
      admin.setPassword(encoder.encode(password));
    }
    users.save(admin);
    ra.addFlashAttribute("success", "Admin profile updated successfully.");
    return "redirect:/admin/profile";
  }
}
