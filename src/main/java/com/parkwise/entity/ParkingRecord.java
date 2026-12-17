package com.parkwise.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "parking_records")
public class ParkingRecord extends BaseEntity {
  @OneToOne(optional = false)
  @JoinColumn(name = "booking_id", unique = true)
  private Booking booking;

  private LocalDateTime entryTime;
  private LocalDateTime exitTime;
  private long durationMinutes;
  private int hourlyRate;
  private int totalFee;

  protected ParkingRecord() {}

  public ParkingRecord(Booking booking, int hourlyRate) {
    this.booking = booking;
    this.hourlyRate = hourlyRate;
    this.entryTime = LocalDateTime.now();
  }

  public void close(LocalDateTime exit, long minutes, int fee) {
    this.exitTime = exit;
    this.durationMinutes = Math.max(0, minutes);
    this.totalFee = fee;
  }

  public Booking getBooking() { return booking; }
  public LocalDateTime getEntryTime() { return entryTime; }
  public LocalDateTime getExitTime() { return exitTime; }
  public long getDurationMinutes() { return durationMinutes; }
  public int getHourlyRate() { return hourlyRate; }
  public int getTotalFee() { return totalFee; }
}
