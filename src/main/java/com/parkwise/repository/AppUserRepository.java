package com.parkwise.repository;

import com.parkwise.entity.AppUser;
import com.parkwise.model.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
  Optional<AppUser> findByEmail(String email);
  List<AppUser> findAllByOrderByIdDesc();
  List<AppUser> findByRoleOrderByIdDesc(Role role);
}
