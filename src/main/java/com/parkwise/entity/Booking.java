package com.parkwise.entity;

import com.parkwise.model.BookingStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {
  @ManyToOne(optional = false)
  private Vehicle vehicle;

  @ManyToOne(optional = false)
  private ParkingSlot slot;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private BookingStatus status = BookingStatus.RESERVED;

  private LocalDateTime createdAt = LocalDateTime.now();

  private String notes;

  @OneToOne(mappedBy = "booking")
  private ParkingRecord record;

  @OneToOne(mappedBy = "booking")
  private Payment payment;

  protected Booking() {}

  public Booking(Vehicle vehicle, ParkingSlot slot) {
    this.vehicle = vehicle;
    this.slot = slot;
  }

  public Vehicle getVehicle() { return vehicle; }
  public ParkingSlot getSlot() { return slot; }
  public BookingStatus getStatus() { return status; }
  public LocalDateTime getCreatedAt() { return createdAt; }
  public String getNotes() { return notes; }
  public ParkingRecord getRecord() { return record; }
  public Payment getPayment() { return payment; }

  public void setStatus(BookingStatus s) { this.status = s; }
  public void setNotes(String notes) {
    this.notes = (notes == null || notes.isBlank()) ? null : notes.trim();
  }
}
