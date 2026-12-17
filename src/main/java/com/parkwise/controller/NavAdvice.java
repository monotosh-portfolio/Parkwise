package com.parkwise.controller;

import com.parkwise.entity.AppUser;
import com.parkwise.model.Role;
import com.parkwise.model.Tariff;
import com.parkwise.model.VehicleType;
import com.parkwise.repository.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NavAdvice {
  private final AppUserRepository users;

  public NavAdvice(AppUserRepository users) {
    this.users = users;
  }

  @ModelAttribute("loggedIn")
  boolean loggedIn(Principal p) {
    return p != null;
  }

  @ModelAttribute("navUser")
  AppUser navUser(Principal p) {
    if (p == null) {
      return null;
    }
    return users.findByEmail(p.getName()).orElse(null);
  }

  @ModelAttribute("isAdmin")
  boolean isAdmin(Principal p) {
    AppUser user = navUser(p);
    return user != null && user.getRole() == Role.ADMIN;
  }

  @ModelAttribute("currentPath")
  String currentPath(HttpServletRequest req) {
    return req.getRequestURI();
  }

  @ModelAttribute("bikeRate")
  int bikeRate() { return Tariff.of(VehicleType.BIKE).hourlyRate(); }

  @ModelAttribute("carRate")
  int carRate() { return Tariff.of(VehicleType.CAR).hourlyRate(); }

  @ModelAttribute("suvRate")
  int suvRate() { return Tariff.of(VehicleType.SUV).hourlyRate(); }
}
