package com.parkwise.repository;

import com.parkwise.entity.ParkingSlot;
import com.parkwise.model.SlotStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {
  List<ParkingSlot> findByActiveTrueOrderByCode();
  List<ParkingSlot> findByActiveTrueAndStatusOrderByCode(SlotStatus status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from ParkingSlot s where s.id = :id")
  Optional<ParkingSlot> lockById(@Param("id") Long id);
}
