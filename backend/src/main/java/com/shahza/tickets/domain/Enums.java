package com.shahza.tickets.domain;
public final class Enums {
  private Enums() {}
  public enum Role { CUSTOMER, AGENT, ADMIN }
  public enum Status { OPEN, IN_PROGRESS, WAITING_ON_CUSTOMER, RESOLVED, CLOSED }
  public enum Priority { LOW, MEDIUM, HIGH, URGENT }
  public enum Category { BILLING, TECHNICAL, ACCOUNT, ORDER, GENERAL }
}
