package com.parkwise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.parkwise.entity.AppUser;
import com.parkwise.entity.Booking;
import com.parkwise.entity.ParkingSlot;
import com.parkwise.model.BookingStatus;
import com.parkwise.model.SlotStatus;
import com.parkwise.model.Tariff;
import com.parkwise.model.VehicleType;
import com.parkwise.repository.AppUserRepository;
import com.parkwise.repository.BookingRepository;
import com.parkwise.repository.ParkingSlotRepository;
import com.parkwise.repository.VehicleRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "classpath:application-test.properties")
class ParkwiseApplicationTests {

  @Autowired private MockMvc mvc;
  @Autowired private AppUserRepository users;
  @Autowired private ParkingSlotRepository slots;
  @Autowired private BookingRepository bookings;
  @Autowired private VehicleRepository vehicles;

  @Test
  void seedDataAndPublicPagesLoad() throws Exception {
    assertThat(users.findByEmail("admin@parkwise.com")).isPresent();
    assertThat(users.findByEmail("user@parkwise.com")).isPresent();
    assertThat(slots.findByActiveTrueOrderByCode().size()).isGreaterThanOrEqualTo(18);

    mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"));
    mvc.perform(get("/slots")).andExpect(status().isOk()).andExpect(view().name("slots"));
    mvc.perform(get("/slots").param("type", "CAR").param("status", "AVAILABLE"))
        .andExpect(status().isOk());
    mvc.perform(get("/login")).andExpect(status().isOk());
    mvc.perform(get("/register")).andExpect(status().isOk());
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void tariffPolymorphicCalculationsWork() {
    LocalDateTime base = LocalDateTime.of(2026, 12, 18, 10, 0);
    assertThat(Tariff.of(VehicleType.BIKE).calculate(0)).isEqualTo(10);
    assertThat(Tariff.of(VehicleType.BIKE).calculate(60)).isEqualTo(10);
    assertThat(Tariff.of(VehicleType.BIKE).calculate(61)).isEqualTo(20);
    assertThat(Tariff.of(VehicleType.CAR).calculate(base, base.plusMinutes(90))).isEqualTo(40);
    assertThat(Tariff.of(VehicleType.SUV).calculate(base, base.plusMinutes(125))).isEqualTo(90);
  }

  @Test
  void securityAndLoginFlowsWork() throws Exception {
    mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
    mvc.perform(get("/admin").with(user("user@parkwise.com").roles("USER")))
        .andExpect(status().isForbidden());

    mvc.perform(formLogin("/login").userParameter("email").user("user@parkwise.com").password("User@123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/dashboard"));

    mvc.perform(formLogin("/login").userParameter("email").user("admin@parkwise.com").password("Admin@123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/dashboard"));

    mvc.perform(formLogin("/login").userParameter("email").user("user@parkwise.com").password("WrongPass"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?error"));

    mvc.perform(logout()).andExpect(status().is3xxRedirection());
  }

  @Test
  void registrationValidationAndSuccess() throws Exception {
    // Invalid phone rejected back to /register
    mvc.perform(post("/register").with(csrf())
            .param("name", "Test User")
            .param("email", "badphone@parkwise.com")
            .param("phone", "123")
            .param("password", "Secret@123")
            .param("confirmPassword", "Secret@123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/register"))
        .andExpect(flash().attributeExists("error"));

    // Valid registration succeeds
    mvc.perform(post("/register").with(csrf())
            .param("name", "Rohan Das")
            .param("email", "rohan@parkwise.com")
            .param("phone", "9876543210")
            .param("password", "Rohan@123")
            .param("confirmPassword", "Rohan@123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?registered"));

    assertThat(users.findByEmail("rohan@parkwise.com")).isPresent();
  }

  @Test
  void fullParkingLifecycleAndUserPagesWork() throws Exception {
    ParkingSlot carSlot = slots.findByActiveTrueAndStatusOrderByCode(SlotStatus.AVAILABLE).stream()
        .filter(s -> s.getType() == VehicleType.CAR)
        .findFirst()
        .orElseThrow();

    // User pages load
    mvc.perform(get("/dashboard").with(user("user@parkwise.com").roles("USER"))).andExpect(status().isOk());
    mvc.perform(get("/vehicles").with(user("user@parkwise.com").roles("USER"))).andExpect(status().isOk());
    mvc.perform(get("/history").with(user("user@parkwise.com").roles("USER"))).andExpect(status().isOk());
    mvc.perform(get("/payments").with(user("user@parkwise.com").roles("USER"))).andExpect(status().isOk());
    mvc.perform(get("/profile").with(user("user@parkwise.com").roles("USER"))).andExpect(status().isOk());

    // Register a vehicle
    mvc.perform(post("/vehicles/add").with(user("user@parkwise.com").roles("USER")).with(csrf())
            .param("type", "CAR")
            .param("number", "WB02Z9999")
            .param("modelName", "Tata Nexon"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/vehicles"))
        .andExpect(flash().attributeExists("success"));

    // Reserve slot
    mvc.perform(post("/book").with(user("user@parkwise.com").roles("USER")).with(csrf())
            .param("slotId", carSlot.getId().toString())
            .param("type", "CAR")
            .param("number", "WB02Z9999")
            .param("modelName", "Tata Nexon"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/dashboard"))
        .andExpect(flash().attributeExists("success"));

    Booking booking = bookings.findAllByOrderByIdDesc().stream()
        .filter(b -> b.getVehicle().getNumber().equals("WB02Z9999"))
        .findFirst()
        .orElseThrow();
    assertThat(booking.getStatus()).isEqualTo(BookingStatus.RESERVED);
    assertThat(slots.findById(carSlot.getId()).orElseThrow().getStatus()).isEqualTo(SlotStatus.RESERVED);

    // Check-in (vehicle entry)
    mvc.perform(post("/booking/" + booking.getId() + "/checkin")
            .with(user("user@parkwise.com").roles("USER")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(bookings.findByIdWithDetails(booking.getId()).orElseThrow().getStatus())
        .isEqualTo(BookingStatus.PARKED);
    assertThat(slots.findById(carSlot.getId()).orElseThrow().getStatus()).isEqualTo(SlotStatus.OCCUPIED);

    // Check-out (vehicle exit + fee calculation)
    mvc.perform(post("/booking/" + booking.getId() + "/checkout")
            .with(user("user@parkwise.com").roles("USER")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    Booking afterExit = bookings.findByIdWithDetails(booking.getId()).orElseThrow();
    assertThat(afterExit.getStatus()).isEqualTo(BookingStatus.COMPLETED);
    assertThat(afterExit.getPayment()).isNotNull();
    assertThat(afterExit.getPayment().getAmount()).isEqualTo(20);
    assertThat(afterExit.getPayment().isPaid()).isFalse();
    assertThat(slots.findById(carSlot.getId()).orElseThrow().getStatus()).isEqualTo(SlotStatus.AVAILABLE);

    // Pay
    mvc.perform(post("/booking/" + booking.getId() + "/pay")
            .with(user("user@parkwise.com").roles("USER")).with(csrf())
            .param("paymentMethod", "UPI"))
        .andExpect(status().is3xxRedirection());
    Booking afterPay = bookings.findByIdWithDetails(booking.getId()).orElseThrow();
    assertThat(afterPay.getPayment().isPaid()).isTrue();
    assertThat(afterPay.getPayment().getTransactionRef()).startsWith("PW-");

    // View receipt
    mvc.perform(get("/receipt/" + booking.getId()).with(user("user@parkwise.com").roles("USER")))
        .andExpect(status().isOk())
        .andExpect(view().name("receipt"));
  }

  @Test
  void adminOperationsAndDirectEntryWork() throws Exception {
    // Admin pages load cleanly
    mvc.perform(get("/admin").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());
    mvc.perform(get("/admin/slots").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());
    mvc.perform(get("/admin/bookings").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());
    mvc.perform(get("/admin/payments").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());
    mvc.perform(get("/admin/customers").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());
    mvc.perform(get("/admin/reports").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());
    mvc.perform(get("/admin/profile").with(user("admin@parkwise.com").roles("ADMIN"))).andExpect(status().isOk());

    // Add & delete a custom slot
    mvc.perform(post("/admin/slot").with(user("admin@parkwise.com").roles("ADMIN")).with(csrf())
            .param("code", "C-99")
            .param("type", "CAR")
            .param("zone", "Zone Test"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/slots"));

    ParkingSlot added = slots.findByActiveTrueOrderByCode().stream()
        .filter(s -> s.getCode().equals("C-99"))
        .findFirst()
        .orElseThrow();

    mvc.perform(post("/admin/slot/" + added.getId() + "/delete")
            .with(user("admin@parkwise.com").roles("ADMIN")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(slots.findById(added.getId()).orElseThrow().isActive()).isFalse();

    // Direct walk-in gate entry
    AppUser demoUser = users.findByEmail("user@parkwise.com").orElseThrow();
    ParkingSlot bikeSlot = slots.findByActiveTrueAndStatusOrderByCode(SlotStatus.AVAILABLE).stream()
        .filter(s -> s.getType() == VehicleType.BIKE)
        .findFirst()
        .orElseThrow();

    mvc.perform(post("/admin/entry").with(user("admin@parkwise.com").roles("ADMIN")).with(csrf())
            .param("userId", demoUser.getId().toString())
            .param("slotId", bikeSlot.getId().toString())
            .param("type", "BIKE")
            .param("number", "WB10K7777")
            .param("modelName", "Pulsar"))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attributeExists("success"));

    Booking walkIn = bookings.findAllByOrderByIdDesc().stream()
        .filter(b -> b.getVehicle().getNumber().equals("WB10K7777"))
        .findFirst()
        .orElseThrow();
    assertThat(walkIn.getStatus()).isEqualTo(BookingStatus.PARKED);

    // Checkout & mark paid by admin
    mvc.perform(post("/admin/booking/" + walkIn.getId() + "/checkout")
            .with(user("admin@parkwise.com").roles("ADMIN")).with(csrf()))
        .andExpect(status().is3xxRedirection());

    mvc.perform(post("/admin/booking/" + walkIn.getId() + "/pay")
            .with(user("admin@parkwise.com").roles("ADMIN")).with(csrf())
            .param("paymentMethod", "CASH"))
        .andExpect(status().is3xxRedirection());

    assertThat(bookings.findByIdWithDetails(walkIn.getId()).orElseThrow().getPayment().isPaid()).isTrue();

    // Admin profile update
    mvc.perform(post("/admin/profile").with(user("admin@parkwise.com").roles("ADMIN")).with(csrf())
            .param("name", "Admin Lead")
            .param("phone", "9111111111"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/profile"));
    assertThat(users.findByEmail("admin@parkwise.com").orElseThrow().getName()).isEqualTo("Admin Lead");

    // Customer detail page
    mvc.perform(get("/admin/customers/" + demoUser.getId()).with(user("admin@parkwise.com").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(view().name("admin-customer-detail"));

    // Toggle customer enabled -> disabled -> enabled
    mvc.perform(post("/admin/user/" + demoUser.getId() + "/toggle")
            .with(user("admin@parkwise.com").roles("ADMIN")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(users.findById(demoUser.getId()).orElseThrow().isEnabled()).isFalse();

    mvc.perform(post("/admin/user/" + demoUser.getId() + "/toggle")
            .with(user("admin@parkwise.com").roles("ADMIN")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(users.findById(demoUser.getId()).orElseThrow().isEnabled()).isTrue();
  }

  @Test
  void cancellationAndVehicleRemovalAndProfileUpdateWork() throws Exception {
    ParkingSlot suvSlot = slots.findByActiveTrueAndStatusOrderByCode(SlotStatus.AVAILABLE).stream()
        .filter(s -> s.getType() == VehicleType.SUV)
        .findFirst()
        .orElseThrow();

    // Reserve and cancel
    mvc.perform(post("/book").with(user("user@parkwise.com").roles("USER")).with(csrf())
            .param("slotId", suvSlot.getId().toString())
            .param("type", "SUV")
            .param("number", "WB44S1122"))
        .andExpect(status().is3xxRedirection());

    Booking b = bookings.findAllByOrderByIdDesc().stream()
        .filter(x -> x.getVehicle().getNumber().equals("WB44S1122"))
        .findFirst()
        .orElseThrow();

    mvc.perform(post("/booking/" + b.getId() + "/cancel")
            .with(user("user@parkwise.com").roles("USER")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(bookings.findById(b.getId()).orElseThrow().getStatus()).isEqualTo(BookingStatus.CANCELLED);
    assertThat(slots.findById(suvSlot.getId()).orElseThrow().getStatus()).isEqualTo(SlotStatus.AVAILABLE);

    // Add and remove unused vehicle
    mvc.perform(post("/vehicles/add").with(user("user@parkwise.com").roles("USER")).with(csrf())
            .param("type", "BIKE")
            .param("number", "WB99T0001"))
        .andExpect(status().is3xxRedirection());

    var unused = vehicles.findByUserOrderByIdDesc(users.findByEmail("user@parkwise.com").orElseThrow()).stream()
        .filter(v -> v.getNumber().equals("WB99T0001"))
        .findFirst()
        .orElseThrow();

    mvc.perform(post("/vehicles/" + unused.getId() + "/delete")
            .with(user("user@parkwise.com").roles("USER")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(vehicles.findById(unused.getId())).isEmpty();

    // User profile update
    mvc.perform(post("/profile").with(user("user@parkwise.com").roles("USER")).with(csrf())
            .param("name", "Demo Driver Updated")
            .param("phone", "9888888888"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/profile"));
    assertThat(users.findByEmail("user@parkwise.com").orElseThrow().getName()).isEqualTo("Demo Driver Updated");
  }
}
