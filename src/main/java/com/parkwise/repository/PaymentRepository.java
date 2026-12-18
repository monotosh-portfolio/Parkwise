package com.parkwise.repository;

import com.parkwise.entity.AppUser;
import com.parkwise.entity.Payment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
  @EntityGraph(attributePaths = {"booking", "booking.vehicle", "booking.vehicle.user", "booking.slot"})
  List<Payment> findAllByOrderByIdDesc();

  @EntityGraph(attributePaths = {"booking", "booking.vehicle", "booking.vehicle.user", "booking.slot"})
  List<Payment> findByBookingVehicleUserOrderByIdDesc(AppUser user);
}
