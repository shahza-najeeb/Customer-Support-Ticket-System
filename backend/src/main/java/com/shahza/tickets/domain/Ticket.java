package com.shahza.tickets.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "tickets")
public class Ticket {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(nullable = false) private String title;
  @Column(nullable = false, length = 4000) private String description;
  @Enumerated(EnumType.STRING) @Column(nullable = false) private Enums.Status status = Enums.Status.OPEN;
  @Enumerated(EnumType.STRING) @Column(nullable = false) private Enums.Priority priority = Enums.Priority.MEDIUM;
  @Enumerated(EnumType.STRING) @Column(nullable = false) private Enums.Category category = Enums.Category.GENERAL;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) private AppUser customer;
  @ManyToOne(fetch = FetchType.LAZY) private AppUser assignee;
  private Instant slaDueAt;
  private Instant resolvedAt;
  @Column(length = 2000) private String aiSummary;
  @Column(length = 2000) private String aiSuggestedReply;
  private Instant createdAt = Instant.now();
  private Instant updatedAt = Instant.now();
  @PreUpdate void touch() { updatedAt = Instant.now(); }
  public Long getId() { return id; }
  public String getTitle() { return title; } public void setTitle(String v) { title = v; }
  public String getDescription() { return description; } public void setDescription(String v) { description = v; }
  public Enums.Status getStatus() { return status; } public void setStatus(Enums.Status v) { status = v; }
  public Enums.Priority getPriority() { return priority; } public void setPriority(Enums.Priority v) { priority = v; }
  public Enums.Category getCategory() { return category; } public void setCategory(Enums.Category v) { category = v; }
  public AppUser getCustomer() { return customer; } public void setCustomer(AppUser v) { customer = v; }
  public AppUser getAssignee() { return assignee; } public void setAssignee(AppUser v) { assignee = v; }
  public Instant getSlaDueAt() { return slaDueAt; } public void setSlaDueAt(Instant v) { slaDueAt = v; }
  public Instant getResolvedAt() { return resolvedAt; } public void setResolvedAt(Instant v) { resolvedAt = v; }
  public String getAiSummary() { return aiSummary; } public void setAiSummary(String v) { aiSummary = v; }
  public String getAiSuggestedReply() { return aiSuggestedReply; } public void setAiSuggestedReply(String v) { aiSuggestedReply = v; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public boolean isSlaBreached() {
    return slaDueAt != null && resolvedAt == null && Instant.now().isAfter(slaDueAt)
        && status != Enums.Status.RESOLVED && status != Enums.Status.CLOSED;
  }
}
