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
import com.parkwise.model.VehicleType;
import com.parkwise.repository.AppUserRepository;
import com.parkwise.repository.BookingRepository;
import com.parkwise.repository.ParkingSlotRepository;
import com.parkwise.repository.PaymentRepository;
import com.parkwise.repository.VehicleRepository;
import com.parkwise.service.ParkingService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WebController {
  private final AppUserRepository users;
  private final ParkingSlotRepository slots;
  private final BookingRepository bookings;
  private final VehicleRepository vehicles;
  private final PaymentRepository payments;
  private final ParkingService parking;
  private final PasswordEncoder encoder;

  public WebController(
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

  private AppUser me(Principal p) {
    if (p == null) {
      throw new AccessDeniedException("Authentication required");
    }
    return users.findByEmail(p.getName())
        .filter(AppUser::isEnabled)
        .orElseThrow(() -> new AccessDeniedException("Account disabled"));
  }

  private void populateSlotStats(Model m) {
    List<ParkingSlot> list = slots.findByActiveTrueOrderByCode();
    m.addAttribute("slots", list);
    m.addAttribute("total", list.size());
    for (SlotStatus st : SlotStatus.values()) {
      m.addAttribute(st.name().toLowerCase(), list.stream().filter(x -> x.getStatus() == st).count());
    }
  }

  private void validateNameAndPhone(String name, String phone) {
    if (name == null || name.isBlank() || name.trim().length() < 2) {
      throw new ParkingException("Please enter your full name (at least 2 characters).");
    }
    if (phone == null || !phone.trim().matches("\\d{10}")) {
      throw new ParkingException("Please enter a valid 10-digit phone number.");
    }
  }

  private void validatePassword(String password) {
    if (password == null || password.length() < 8 || password.length() > 64) {
      throw new ParkingException("Password must be between 8 and 64 characters.");
    }
  }

  @GetMapping("/")
  String home(Model m) {
    populateSlotStats(m);
    return "index";
  }

  @GetMapping("/slots")
  String availableSlots(
      @RequestParam(name = "type", required = false) String typeFilter,
      @RequestParam(name = "status", required = false) String statusFilter,
      @RequestParam(name = "q", required = false) String query,
      Model m) {
    populateSlotStats(m);
    @SuppressWarnings("unchecked")
    List<ParkingSlot> all = (List<ParkingSlot>) m.getAttribute("slots");
    String q = query == null ? "" : query.trim().toLowerCase();
    List<ParkingSlot> filtered = all.stream()
        .filter(s -> typeFilter == null || typeFilter.isBlank() || s.getType().name().equalsIgnoreCase(typeFilter))
        .filter(s -> statusFilter == null || statusFilter.isBlank() || s.getStatus().name().equalsIgnoreCase(statusFilter))
        .filter(s -> q.isEmpty()
            || s.getCode().toLowerCase().contains(q)
            || s.getZone().toLowerCase().contains(q)
            || s.getType().name().toLowerCase().contains(q))
        .toList();
    m.addAttribute("filteredSlots", filtered);
    m.addAttribute("selectedType", typeFilter == null ? "" : typeFilter);
    m.addAttribute("selectedStatus", statusFilter == null ? "" : statusFilter);
    m.addAttribute("query", query == null ? "" : query);
    return "slots";
  }

  @GetMapping("/login")
  String login(Principal p) {
    if (p != null) {
      return "redirect:/dashboard";
    }
    return "login";
  }

  @GetMapping("/register")
  String registerPage(Principal p) {
    if (p != null) {
      return "redirect:/dashboard";
    }
    return "register";
  }

  @PostMapping("/register")
  String register(
      @RequestParam("name") String name,
      @RequestParam("email") String email,
      @RequestParam("phone") String phone,
      @RequestParam("password") String password,
      @RequestParam(name = "confirmPassword", required = false) String confirmPassword) {
    String mail = email == null ? "" : email.trim().toLowerCase();
    validateNameAndPhone(name, phone);
    validatePassword(password);
    if (confirmPassword != null && !password.equals(confirmPassword)) {
      throw new ParkingException("Passwords do not match.");
    }
    if (!mail.matches("\\S+@\\S+\\.\\S+")) {
      throw new ParkingException("Please enter a valid email address.");
    }
    if (users.findByEmail(mail).isPresent()) {
      throw new ParkingException("That email address is already registered.");
    }
    users.save(new AppUser(name.trim(), mail, encoder.encode(password), phone.trim(), Role.USER));
    return "redirect:/login?registered";
  }

  @GetMapping("/dashboard")
  String dashboard(
      Principal p,
      @RequestParam(name = "slotId", required = false) Long preselectedSlotId,
      Model m) {
    AppUser user = me(p);
    if (user.getRole() == Role.ADMIN) {
      return "redirect:/admin";
    }
    populateSlotStats(m);
    List<Booking> userBookings = bookings.findByVehicleUserOrderByIdDesc(user);
    List<Vehicle> userVehicles = vehicles.findByUserOrderByIdDesc(user);
    List<Payment> userPayments = payments.findByBookingVehicleUserOrderByIdDesc(user);

    long activeCount = userBookings.stream()
        .filter(b -> b.getStatus() == BookingStatus.RESERVED || b.getStatus() == BookingStatus.PARKED)
        .count();
    long pendingPaymentsCount = userPayments.stream().filter(pay -> !pay.isPaid()).count();
    int totalSpent = userPayments.stream().filter(Payment::isPaid).mapToInt(Payment::getAmount).sum();

    m.addAttribute("user", user);
    m.addAttribute("bookings", userBookings);
    m.addAttribute("vehicles", userVehicles);
    m.addAttribute("activeCount", activeCount);
    m.addAttribute("pendingPaymentsCount", pendingPaymentsCount);
    m.addAttribute("totalSpent", totalSpent);
    m.addAttribute("preselectedSlotId", preselectedSlotId);
    return "dashboard";
  }

  @PostMapping("/book")
  String book(
      Principal p,
      @RequestParam("slotId") Long slotId,
      @RequestParam("type") VehicleType type,
      @RequestParam("number") String number,
      @RequestParam(name = "modelName", required = false) String modelName,
      @RequestParam(name = "notes", required = false) String notes,
      RedirectAttributes ra) {
    Booking b = parking.book(me(p), slotId, type, number, modelName, notes);
    ra.addFlashAttribute("success",
        "Slot " + b.getSlot().getCode() + " reserved for " + b.getVehicle().getNumber() + ". Check in when you arrive.");
    return "redirect:/dashboard";
  }

  @GetMapping("/vehicles")
  String vehiclesPage(Principal p, Model m) {
    AppUser user = me(p);
    if (user.getRole() == Role.ADMIN) {
      return "redirect:/admin";
    }
    m.addAttribute("user", user);
    m.addAttribute("vehicles", vehicles.findByUserOrderByIdDesc(user));
    return "vehicles";
  }

  @PostMapping("/vehicles/add")
  String addVehicle(
      Principal p,
      @RequestParam("type") VehicleType type,
      @RequestParam("number") String number,
      @RequestParam(name = "modelName", required = false) String modelName,
      RedirectAttributes ra) {
    Vehicle saved = parking.registerVehicle(me(p), type, number, modelName);
    ra.addFlashAttribute("success", "Vehicle " + saved.getNumber() + " (" + saved.getType() + ") saved to your garage.");
    return "redirect:/vehicles";
  }

  @PostMapping("/vehicles/{id}/delete")
  String deleteVehicle(Principal p, @PathVariable("id") Long id, RedirectAttributes ra) {
    parking.deleteVehicle(me(p), id);
    ra.addFlashAttribute("success", "Vehicle removed from your garage.");
    return "redirect:/vehicles";
  }

  @PostMapping("/booking/{id}/{action}")
  String act(
      Principal p,
      @PathVariable("id") Long id,
      @PathVariable("action") String action,
      @RequestParam(name = "paymentMethod", required = false) String paymentMethod,
      HttpServletRequest req,
      RedirectAttributes ra) {
    parking.act(id, action, me(p), paymentMethod);
    ra.addFlashAttribute("success", actionMessage(action));
    return "redirect:" + safeReturnPath(req, "/dashboard");
  }

  @GetMapping("/history")
  String history(
      Principal p,
      @RequestParam(name = "status", required = false) String statusFilter,
      @RequestParam(name = "q", required = false) String query,
      Model m) {
    AppUser user = me(p);
    if (user.getRole() == Role.ADMIN) {
      return "redirect:/admin/bookings";
    }
    String q = query == null ? "" : query.trim().toLowerCase();
    List<Booking> all = bookings.findByVehicleUserOrderByIdDesc(user).stream()
        .filter(b -> statusFilter == null || statusFilter.isBlank() || b.getStatus().name().equalsIgnoreCase(statusFilter))
        .filter(b -> q.isEmpty()
            || b.getVehicle().getNumber().toLowerCase().contains(q)
            || b.getSlot().displayCode().toLowerCase().contains(q))
        .toList();
    m.addAttribute("user", user);
    m.addAttribute("bookings", all);
    m.addAttribute("selectedStatus", statusFilter == null ? "" : statusFilter);
    m.addAttribute("query", query == null ? "" : query);
    return "history";
  }

  @GetMapping("/payments")
  String paymentsPage(
      Principal p,
      @RequestParam(name = "status", required = false) String statusFilter,
      Model m) {
    AppUser user = me(p);
    if (user.getRole() == Role.ADMIN) {
      return "redirect:/admin/payments";
    }
    List<Payment> all = payments.findByBookingVehicleUserOrderByIdDesc(user);
    int paidTotal = all.stream().filter(Payment::isPaid).mapToInt(Payment::getAmount).sum();
    int pendingTotal = all.stream().filter(pay -> !pay.isPaid()).mapToInt(Payment::getAmount).sum();

    List<Payment> filtered = all.stream()
        .filter(pay -> statusFilter == null || statusFilter.isBlank()
            || ("PAID".equalsIgnoreCase(statusFilter) && pay.isPaid())
            || ("PENDING".equalsIgnoreCase(statusFilter) && !pay.isPaid()))
        .toList();

    m.addAttribute("user", user);
    m.addAttribute("payments", filtered);
    m.addAttribute("paidTotal", paidTotal);
    m.addAttribute("pendingTotal", pendingTotal);
    m.addAttribute("selectedStatus", statusFilter == null ? "" : statusFilter);
    return "payments";
  }

  @GetMapping("/receipt/{id}")
  String receipt(Principal p, @PathVariable("id") Long id, Model m) {
    AppUser viewer = me(p);
    Booking booking = parking.getBookingForReceipt(id, viewer);
    m.addAttribute("booking", booking);
    m.addAttribute("viewer", viewer);
    return "receipt";
  }

  @GetMapping("/profile")
  String profilePage(Principal p, Model m) {
    AppUser user = me(p);
    if (user.getRole() == Role.ADMIN) {
      return "redirect:/admin/profile";
    }
    m.addAttribute("user", user);
    m.addAttribute("vehiclesCount", vehicles.findByUserOrderByIdDesc(user).size());
    m.addAttribute("bookingsCount", bookings.findByVehicleUserOrderByIdDesc(user).size());
    return "profile";
  }

  @PostMapping("/profile")
  String updateProfile(
      Principal p,
      @RequestParam("name") String name,
      @RequestParam("phone") String phone,
      @RequestParam(name = "password", defaultValue = "") String password,
      RedirectAttributes ra) {
    AppUser u = me(p);
    validateNameAndPhone(name, phone);
    u.updateProfile(name.trim(), phone.trim());
    if (!password.isEmpty()) {
      validatePassword(password);
      u.setPassword(encoder.encode(password));
    }
    users.save(u);
    ra.addFlashAttribute("success", "Your profile details have been updated.");
    return u.getRole() == Role.ADMIN ? "redirect:/admin/profile" : "redirect:/profile";
  }

  static String actionMessage(String action) {
    return switch (action) {
      case "checkin" -> "Vehicle checked in! Parking timer has started.";
      case "checkout" -> "Vehicle checked out! Parking fee has been calculated.";
      case "cancel" -> "Reservation cancelled and slot released.";
      case "pay" -> "Payment recorded successfully. Receipt is ready.";
      default -> "Booking updated.";
    };
  }

  static String safeReturnPath(HttpServletRequest req, String fallback) {
    String referer = req.getHeader("Referer");
    if (referer != null && !referer.isBlank()) {
      try {
        String path = URI.create(referer).getPath();
        if (path != null && path.startsWith("/") && !path.startsWith("//")) {
          return path;
        }
      } catch (IllegalArgumentException ignored) {
      }
    }
    return fallback;
  }
}
