package com.parkwise.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {
  @OneToOne(optional = false)
  @JoinColumn(name = "booking_id", unique = true)
  private Booking booking;

  private int amount;
  private boolean paid;
  private String paymentMethod;
  private String transactionRef;
  private LocalDateTime paidAt;

  protected Payment() {}

  public Payment(Booking booking, int amount) {
    this.booking = booking;
    this.amount = amount;
  }

  public Booking getBooking() { return booking; }
  public int getAmount() { return amount; }
  public boolean isPaid() { return paid; }
  public String getPaymentMethod() { return paymentMethod; }
  public String getTransactionRef() { return transactionRef; }
  public LocalDateTime getPaidAt() { return paidAt; }

  public void markPaid(String method) {
    this.paid = true;
    this.paidAt = LocalDateTime.now();
    this.paymentMethod = (method == null || method.isBlank()) ? "UPI" : method.trim().toUpperCase();
    this.transactionRef = String.format("PW-%d-%05d", this.paidAt.getYear(), booking.getId());
  }
}
