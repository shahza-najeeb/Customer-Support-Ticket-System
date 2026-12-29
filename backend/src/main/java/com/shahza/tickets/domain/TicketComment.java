package com.shahza.tickets.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "ticket_comments")
public class TicketComment {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) private Ticket ticket;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) private AppUser author;
  @Column(nullable = false, length = 4000) private String body;
  private boolean internalNote;
  private Instant createdAt = Instant.now();
  public TicketComment() {}
  public TicketComment(Ticket ticket, AppUser author, String body, boolean internalNote) {
    this.ticket = ticket; this.author = author; this.body = body; this.internalNote = internalNote;
  }
  public Long getId() { return id; }
  public Ticket getTicket() { return ticket; }
  public AppUser getAuthor() { return author; }
  public String getBody() { return body; }
  public boolean isInternalNote() { return internalNote; }
  public Instant getCreatedAt() { return createdAt; }
}
