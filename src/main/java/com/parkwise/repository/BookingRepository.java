package com.parkwise.repository;

import com.parkwise.entity.AppUser;
import com.parkwise.entity.Booking;
import com.parkwise.entity.Vehicle;
import com.parkwise.model.BookingStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
  @EntityGraph(attributePaths = {"vehicle", "vehicle.user", "slot", "record", "payment"})
  List<Booking> findByVehicleUserOrderByIdDesc(AppUser user);

  @EntityGraph(attributePaths = {"vehicle", "vehicle.user", "slot", "record", "payment"})
  List<Booking> findAllByOrderByIdDesc();

  @EntityGraph(attributePaths = {"vehicle", "vehicle.user", "slot", "record", "payment"})
  @Query("select b from Booking b where b.id = :id")
  Optional<Booking> findByIdWithDetails(@Param("id") Long id);

  boolean existsByVehicleNumberAndStatusIn(String number, List<BookingStatus> statuses);
  boolean existsByVehicleAndStatusIn(Vehicle vehicle, List<BookingStatus> statuses);
  boolean existsByVehicle(Vehicle vehicle);
}
