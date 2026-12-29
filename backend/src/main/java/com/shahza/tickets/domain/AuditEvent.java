package com.shahza.tickets.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "audit_events")
public class AuditEvent {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) private Ticket ticket;
  @Column(nullable = false) private String actorEmail;
  @Column(nullable = false) private String action;
  @Column(length = 1000) private String detail;
  private Instant createdAt = Instant.now();
  public AuditEvent() {}
  public AuditEvent(Ticket ticket, String actorEmail, String action, String detail) {
    this.ticket = ticket; this.actorEmail = actorEmail; this.action = action; this.detail = detail;
  }
  public Long getId() { return id; }
  public String getActorEmail() { return actorEmail; }
  public String getAction() { return action; }
  public String getDetail() { return detail; }
  public Instant getCreatedAt() { return createdAt; }
}
