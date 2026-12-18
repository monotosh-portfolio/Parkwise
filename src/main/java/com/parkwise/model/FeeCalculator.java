package com.parkwise.model;
import java.time.LocalDateTime;
public interface FeeCalculator {
  int calculate(long minutes);
  int calculate(LocalDateTime entry, LocalDateTime exit);
}
