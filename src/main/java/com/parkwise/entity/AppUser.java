package com.parkwise.entity;

import com.parkwise.model.Role;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class AppUser extends BaseEntity {
  @Column(nullable = false)
  private String name;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(nullable = false)
  private String password;

  private String phone;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role;

  private boolean enabled = true;

  private LocalDateTime createdAt = LocalDateTime.now();

  protected AppUser() {}

  public AppUser(String name, String email, String password, String phone, Role role) {
    this.name = name;
    this.email = email;
    this.password = password;
    this.phone = phone;
    this.role = role;
  }

  public String getName() { return name; }
  public String getEmail() { return email; }
  public String getPassword() { return password; }
  public String getPhone() { return phone; }
  public Role getRole() { return role; }
  public boolean isEnabled() { return enabled; }
  public LocalDateTime getCreatedAt() { return createdAt; }

  public void updateProfile(String name, String phone) {
    this.name = name;
    this.phone = phone;
  }

  public void setPassword(String p) { this.password = p; }
  public void setEnabled(boolean v) { this.enabled = v; }
}
