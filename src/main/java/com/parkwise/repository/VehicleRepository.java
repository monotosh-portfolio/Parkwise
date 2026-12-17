package com.parkwise.repository;

import com.parkwise.entity.AppUser;
import com.parkwise.entity.Vehicle;
import com.parkwise.model.VehicleType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
  @EntityGraph(attributePaths = {"user"})
  List<Vehicle> findByUserOrderByIdDesc(AppUser user);

  Optional<Vehicle> findByUserAndNumberAndType(AppUser user, String number, VehicleType type);
}
