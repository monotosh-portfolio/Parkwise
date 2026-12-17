package com.parkwise.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.parkwise.model.*;
@MappedSuperclass
public abstract class BaseEntity {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  public Long getId() { return id; }
}
