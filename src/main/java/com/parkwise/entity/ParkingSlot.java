package com.parkwise.entity;

import com.parkwise.model.SlotStatus;
import com.parkwise.model.Tariff;
import com.parkwise.model.VehicleType;
import jakarta.persistence.*;

@Entity
@Table(name = "parking_slots")
public class ParkingSlot extends BaseEntity {
  @Column(nullable = false, unique = true)
  private String code;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private VehicleType type;

  @Column(nullable = false)
  private String zone = "Zone A";

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SlotStatus status = SlotStatus.AVAILABLE;

  private boolean active = true;

  protected ParkingSlot() {}

  public ParkingSlot(String code, VehicleType type) {
    this(code, type, defaultZoneFor(type));
  }

  public ParkingSlot(String code, VehicleType type, String zone) {
    this.code = code;
    this.type = type;
    this.zone = (zone == null || zone.isBlank()) ? defaultZoneFor(type) : zone.trim();
  }

  public static String defaultZoneFor(VehicleType type) {
    return switch (type) {
      case BIKE -> "Zone A - Ground";
      case CAR -> "Zone B - Level 1";
      case SUV -> "Zone C - Level 2";
    };
  }

  public String getCode() { return code; }
  public VehicleType getType() { return type; }
  public String getZone() { return zone != null ? zone : defaultZoneFor(type); }
  public SlotStatus getStatus() { return status; }
  public boolean isActive() { return active; }

  public int getHourlyRate() {
    return Tariff.of(type).hourlyRate();
  }

  public String displayCode() {
    if (active) {
      return code;
    }
    int idx = code.indexOf("-removed-");
    return (idx > 0 ? code.substring(0, idx) : code) + " (Retired)";
  }

  public void edit(String code, VehicleType type, String zone) {
    this.code = code;
    this.type = type;
    this.zone = (zone == null || zone.isBlank()) ? defaultZoneFor(type) : zone.trim();
  }

  public void setStatus(SlotStatus s) { this.status = s; }

  public void retire() {
    this.active = false;
    this.code = this.code + "-removed-" + getId();
  }
}
