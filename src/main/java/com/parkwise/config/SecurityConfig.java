package com.parkwise.config;

import com.parkwise.entity.AppUser;
import com.parkwise.entity.ParkingSlot;
import com.parkwise.entity.Vehicle;
import com.parkwise.model.Role;
import com.parkwise.model.VehicleType;
import com.parkwise.repository.AppUserRepository;
import com.parkwise.repository.ParkingSlotRepository;
import com.parkwise.repository.VehicleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

  @Bean
  PasswordEncoder encoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService userDetails(AppUserRepository repo) {
    return email -> repo.findByEmail(email.trim().toLowerCase())
        .map(u -> User.withUsername(u.getEmail())
            .password(u.getPassword())
            .roles(u.getRole().name())
            .disabled(!u.isEnabled())
            .build())
        .orElseThrow(() -> new UsernameNotFoundException(email));
  }

  @Bean
  SecurityFilterChain chain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(a -> a
            .requestMatchers("/", "/slots", "/login", "/register", "/css/**", "/js/**", "/images/**", "/error",
                "/actuator/health", "/favicon.ico")
            .permitAll()
            .requestMatchers("/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated())
        .formLogin(f -> f
            .loginPage("/login")
            .usernameParameter("email")
            .defaultSuccessUrl("/dashboard", true)
            .permitAll())
        .logout(l -> l
            .logoutUrl("/logout")
            .logoutSuccessUrl("/login?logout")
            .permitAll());
    return http.build();
  }

  @Bean
  CommandLineRunner seed(
      AppUserRepository users,
      ParkingSlotRepository slots,
      VehicleRepository vehicles,
      PasswordEncoder enc) {
    return args -> {
      if (users.findByEmail("admin@parkwise.com").isEmpty()) {
        users.save(new AppUser("Admin Manager", "admin@parkwise.com", enc.encode("Admin@123"), "9000000001", Role.ADMIN));
      }
      AppUser demoUser = users.findByEmail("user@parkwise.com").orElseGet(() ->
          users.save(new AppUser("Demo Driver", "user@parkwise.com", enc.encode("User@123"), "9000000002", Role.USER)));

      if (slots.count() == 0) {
        for (VehicleType t : VehicleType.values()) {
          for (int i = 1; i <= 6; i++) {
            slots.save(new ParkingSlot(t.name().charAt(0) + "-0" + i, t, ParkingSlot.defaultZoneFor(t)));
          }
        }
      }

      if (vehicles.findByUserOrderByIdDesc(demoUser).isEmpty()) {
        vehicles.save(new Vehicle("WB39A1234", VehicleType.CAR, "Honda City", demoUser));
        vehicles.save(new Vehicle("WB39B5678", VehicleType.BIKE, "Yamaha MT-15", demoUser));
      }
    };
  }
}
