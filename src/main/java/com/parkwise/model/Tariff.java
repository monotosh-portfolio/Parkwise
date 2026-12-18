package com.parkwise.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/** Abstraction: each vehicle tariff supplies its own rate. Every started hour is charged. */
public abstract class Tariff implements FeeCalculator {
  private static final Map<VehicleType, Tariff> ALL = new EnumMap<>(VehicleType.class);

  static {
    ALL.put(VehicleType.BIKE, new Bike());
    ALL.put(VehicleType.CAR, new Car());
    ALL.put(VehicleType.SUV, new Suv());
  }

  public static Tariff of(VehicleType type) {
    Tariff tariff = ALL.get(type);
    if (tariff == null) {
      throw new IllegalArgumentException("Unsupported vehicle type: " + type);
    }
    return tariff;
  }

  public abstract int hourlyRate();

  public abstract String label();

  @Override
  public int calculate(long minutes) {
    long safeMinutes = Math.max(0, minutes);
    return (int) Math.max(1, (safeMinutes + 59) / 60) * hourlyRate();
  }

  @Override
  public int calculate(LocalDateTime entry, LocalDateTime exit) {
    if (entry == null || exit == null) {
      return hourlyRate();
    }
    return calculate(Duration.between(entry, exit).toMinutes());
  }

  static class Bike extends Tariff {
    @Override
    public int hourlyRate() { return 10; }
    @Override
    public String label() { return "Two-Wheeler / Bike"; }
  }

  static class Car extends Tariff {
    @Override
    public int hourlyRate() { return 20; }
    @Override
    public String label() { return "Hatchback / Sedan"; }
  }

  static class Suv extends Tariff {
    @Override
    public int hourlyRate() { return 30; }
    @Override
    public String label() { return "SUV / MPV"; }
  }
}
