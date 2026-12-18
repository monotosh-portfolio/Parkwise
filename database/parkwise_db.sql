-- ============================================================================
-- PARKWISE Smart Parking Management System - MySQL / MariaDB Schema
-- Database: parkwise_db (Compatible with XAMPP MariaDB 10.4+ & MySQL 8.0+)
-- Note: Default demo users (admin@parkwise.com, user@parkwise.com) are seeded
-- automatically on application startup with BCrypt-hashed passwords.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS parkwise_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE parkwise_db;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  email VARCHAR(255) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  phone VARCHAR(20),
  role ENUM('ADMIN', 'USER') NOT NULL,
  enabled BIT(1) NOT NULL DEFAULT b'1',
  created_at DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS parking_slots (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(255) NOT NULL UNIQUE,
  type ENUM('BIKE', 'CAR', 'SUV') NOT NULL,
  zone VARCHAR(100) NOT NULL DEFAULT 'Zone A',
  status ENUM('AVAILABLE', 'OCCUPIED', 'RESERVED') NOT NULL DEFAULT 'AVAILABLE',
  active BIT(1) NOT NULL DEFAULT b'1'
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vehicles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  number VARCHAR(30) NOT NULL,
  type ENUM('BIKE', 'CAR', 'SUV') NOT NULL,
  model_name VARCHAR(120),
  user_id BIGINT NOT NULL,
  created_at DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_vehicle_user_number_type UNIQUE (user_id, number, type),
  CONSTRAINT fk_vehicle_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  vehicle_id BIGINT NOT NULL,
  slot_id BIGINT NOT NULL,
  status ENUM('CANCELLED', 'COMPLETED', 'PARKED', 'RESERVED') NOT NULL DEFAULT 'RESERVED',
  created_at DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6),
  notes VARCHAR(255),
  CONSTRAINT fk_booking_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
  CONSTRAINT fk_booking_slot FOREIGN KEY (slot_id) REFERENCES parking_slots(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS parking_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL UNIQUE,
  entry_time DATETIME(6),
  exit_time DATETIME(6),
  duration_minutes BIGINT NOT NULL DEFAULT 0,
  hourly_rate INT NOT NULL,
  total_fee INT NOT NULL DEFAULT 0 CHECK (total_fee >= 0),
  CONSTRAINT fk_record_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL UNIQUE,
  amount INT NOT NULL CHECK (amount >= 0),
  paid BIT(1) NOT NULL DEFAULT b'0',
  payment_method VARCHAR(30),
  transaction_ref VARCHAR(60),
  paid_at DATETIME(6),
  CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_bookings_status ON bookings(status);
CREATE INDEX idx_slots_status_active ON parking_slots(status, active);
CREATE INDEX idx_payments_paid ON payments(paid);

-- Initial 18 Parking Bays across 3 Zones
INSERT IGNORE INTO parking_slots (code, type, zone) VALUES
  ('B-01', 'BIKE', 'Zone A - Ground'),
  ('B-02', 'BIKE', 'Zone A - Ground'),
  ('B-03', 'BIKE', 'Zone A - Ground'),
  ('B-04', 'BIKE', 'Zone A - Ground'),
  ('B-05', 'BIKE', 'Zone A - Ground'),
  ('B-06', 'BIKE', 'Zone A - Ground'),
  ('C-01', 'CAR',  'Zone B - Level 1'),
  ('C-02', 'CAR',  'Zone B - Level 1'),
  ('C-03', 'CAR',  'Zone B - Level 1'),
  ('C-04', 'CAR',  'Zone B - Level 1'),
  ('C-05', 'CAR',  'Zone B - Level 1'),
  ('C-06', 'CAR',  'Zone B - Level 1'),
  ('S-01', 'SUV',  'Zone C - Level 2'),
  ('S-02', 'SUV',  'Zone C - Level 2'),
  ('S-03', 'SUV',  'Zone C - Level 2'),
  ('S-04', 'SUV',  'Zone C - Level 2'),
  ('S-05', 'SUV',  'Zone C - Level 2'),
  ('S-06', 'SUV',  'Zone C - Level 2');
