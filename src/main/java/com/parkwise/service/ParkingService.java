package com.parkwise.service;

import com.parkwise.entity.*;
import com.parkwise.exception.ParkingException;
import com.parkwise.model.*;
import com.parkwise.repository.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ParkingService {
  private final ParkingSlotRepository slots;
  private final VehicleRepository vehicles;
  private final BookingRepository bookings;
  private final ParkingRecordRepository records;
  private final PaymentRepository payments;

  public ParkingService(
      ParkingSlotRepository slots,
      VehicleRepository vehicles,
      BookingRepository bookings,
      ParkingRecordRepository records,
      PaymentRepository payments) {
    this.slots = slots;
    this.vehicles = vehicles;
    this.bookings = bookings;
    this.records = records;
    this.payments = payments;
  }

  public String normalizePlate(String number) {
    String plate = number == null ? "" : number.replaceAll("[\\s-]", "").toUpperCase();
    if (!plate.matches("[A-Z0-9]{5,12}")) {
      throw new ParkingException("Enter a valid vehicle number (5-12 letters/digits, e.g. WB39A1234).");
    }
    return plate;
  }

  public Vehicle registerVehicle(AppUser user, VehicleType type, String number, String modelName) {
    String plate = normalizePlate(number);
    return vehicles.findByUserAndNumberAndType(user, plate, type)
        .map(existing -> {
          if (modelName != null && !modelName.isBlank()) {
            existing.setModelName(modelName);
            return vehicles.save(existing);
          }
          return existing;
        })
        .orElseGet(() -> vehicles.save(new Vehicle(plate, type, modelName, user)));
  }

  public void deleteVehicle(AppUser user, Long vehicleId) {
    Vehicle vehicle = vehicles.findById(vehicleId)
        .filter(v -> v.getUser().getId().equals(user.getId()))
        .orElseThrow(() -> new ParkingException("Vehicle not found."));
    if (bookings.existsByVehicleAndStatusIn(vehicle, List.of(BookingStatus.RESERVED, BookingStatus.PARKED))) {
      throw new ParkingException("Cannot remove a vehicle that has an active reservation or is currently parked.");
    }
    if (bookings.existsByVehicle(vehicle)) {
      throw new ParkingException("This vehicle has past parking records and cannot be deleted.");
    }
    vehicles.delete(vehicle);
  }

  public Booking book(AppUser user, Long slotId, VehicleType type, String number, String modelName, String notes) {
    String plate = normalizePlate(number);
    ParkingSlot slot = slot(slotId);
    if (slot.getStatus() != SlotStatus.AVAILABLE) {
      throw new ParkingException("That slot was just taken. Please pick another available slot.");
    }
    if (slot.getType() != type) {
      throw new ParkingException("Slot " + slot.getCode() + " is reserved for " + slot.getType() + " vehicles only.");
    }
    if (bookings.existsByVehicleNumberAndStatusIn(plate, List.of(BookingStatus.RESERVED, BookingStatus.PARKED))) {
      throw new ParkingException("Vehicle " + plate + " already has an active reservation or parked session.");
    }
    Vehicle vehicle = registerVehicle(user, type, plate, modelName);
    slot.setStatus(SlotStatus.RESERVED);
    Booking booking = new Booking(vehicle, slot);
    booking.setNotes(notes);
    return bookings.save(booking);
  }

  public Booking directEntry(AppUser customer, Long slotId, VehicleType type, String number, String modelName, String notes) {
    String plate = normalizePlate(number);
    ParkingSlot slot = slot(slotId);
    if (slot.getStatus() != SlotStatus.AVAILABLE) {
      throw new ParkingException("Slot " + slot.getCode() + " is not available for entry.");
    }
    if (slot.getType() != type) {
      throw new ParkingException("Slot " + slot.getCode() + " is for " + slot.getType() + " vehicles only.");
    }
    if (bookings.existsByVehicleNumberAndStatusIn(plate, List.of(BookingStatus.RESERVED, BookingStatus.PARKED))) {
      throw new ParkingException("Vehicle " + plate + " already has an active reservation or parked session.");
    }
    Vehicle vehicle = registerVehicle(customer, type, plate, modelName);
    slot.setStatus(SlotStatus.OCCUPIED);
    Booking booking = new Booking(vehicle, slot);
    booking.setStatus(BookingStatus.PARKED);
    booking.setNotes(notes);
    booking = bookings.save(booking);
    records.save(new ParkingRecord(booking, Tariff.of(type).hourlyRate()));
    return booking;
  }

  /** action: checkin, checkout, cancel or pay. A null owner means an admin is acting. */
  public void act(Long id, String action, AppUser owner, String paymentMethod) {
    Booking b = bookings.findByIdWithDetails(id).orElseThrow(() -> new ParkingException("Booking not found."));
    if (owner != null && !b.getVehicle().getUser().getId().equals(owner.getId())) {
      throw new ParkingException("Booking not found.");
    }
    if ("checkin".equals(action) && b.getStatus() == BookingStatus.RESERVED) {
      b.setStatus(BookingStatus.PARKED);
      b.getSlot().setStatus(SlotStatus.OCCUPIED);
      records.save(new ParkingRecord(b, Tariff.of(b.getVehicle().getType()).hourlyRate()));
    } else if ("cancel".equals(action) && b.getStatus() == BookingStatus.RESERVED) {
      b.setStatus(BookingStatus.CANCELLED);
      b.getSlot().setStatus(SlotStatus.AVAILABLE);
    } else if ("checkout".equals(action) && b.getStatus() == BookingStatus.PARKED) {
      LocalDateTime entry = b.getRecord().getEntryTime();
      LocalDateTime exit = LocalDateTime.now();
      long minutes = Math.max(0, Duration.between(entry, exit).toMinutes());
      int fee = Tariff.of(b.getVehicle().getType()).calculate(entry, exit);
      b.getRecord().close(exit, minutes, fee);
      b.setStatus(BookingStatus.COMPLETED);
      b.getSlot().setStatus(SlotStatus.AVAILABLE);
      payments.save(new Payment(b, fee));
    } else if ("pay".equals(action) && b.getPayment() != null && !b.getPayment().isPaid()) {
      b.getPayment().markPaid(paymentMethod);
    } else {
      throw new ParkingException("That action is not allowed for the current booking state.");
    }
  }

  public Booking getBookingForReceipt(Long id, AppUser viewer) {
    Booking b = bookings.findByIdWithDetails(id).orElseThrow(() -> new ParkingException("Booking not found."));
    if (viewer.getRole() != Role.ADMIN && !b.getVehicle().getUser().getId().equals(viewer.getId())) {
      throw new ParkingException("Booking not found.");
    }
    return b;
  }

  public void saveSlot(Long id, String code, VehicleType type, String zone) {
    String c = code == null ? "" : code.trim().toUpperCase();
    if (!c.matches("[A-Z0-9-]{1,10}")) {
      throw new ParkingException("Slot code must be 1-10 letters, numbers, or hyphens.");
    }
    if (id == null) {
      slots.save(new ParkingSlot(c, type, zone));
    } else {
      free(id).edit(c, type, zone);
    }
  }

  public void deleteSlot(Long id) {
    free(id).retire();
  }

  private ParkingSlot free(Long id) {
    ParkingSlot s = slot(id);
    if (s.getStatus() != SlotStatus.AVAILABLE) {
      throw new ParkingException("Only available slots can be edited or removed.");
    }
    return s;
  }

  private ParkingSlot slot(Long id) {
    return slots.lockById(id).filter(ParkingSlot::isActive).orElseThrow(() -> new ParkingException("Slot not found."));
  }
}
