package com.parkwise.entity;

import com.parkwise.model.VehicleType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicles", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "number", "type"}))
public class Vehicle extends BaseEntity {
  @Column(nullable = false)
  private String number;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private VehicleType type;

  private String modelName;

  @ManyToOne(optional = false)
  @JoinColumn(name = "user_id")
  private AppUser user;

  private LocalDateTime createdAt = LocalDateTime.now();

  protected Vehicle() {}

  public Vehicle(String number, VehicleType type, AppUser user) {
    this(number, type, null, user);
  }

  public Vehicle(String number, VehicleType type, String modelName, AppUser user) {
    this.number = number;
    this.type = type;
    this.modelName = (modelName == null || modelName.isBlank()) ? null : modelName.trim();
    this.user = user;
  }

  public String getNumber() { return number; }
  public VehicleType getType() { return type; }
  public String getModelName() { return modelName; }
  public AppUser getUser() { return user; }
  public LocalDateTime getCreatedAt() { return createdAt; }

  public void setModelName(String modelName) {
    this.modelName = (modelName == null || modelName.isBlank()) ? null : modelName.trim();
  }
}
