package com.shahza.tickets.service;
import com.shahza.tickets.domain.*;
import com.shahza.tickets.repository.*;
import com.shahza.tickets.web.Dtos;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
@Service @Transactional
public class TicketService {
  private final TicketRepository tickets;
  private final CommentRepository comments;
  private final AuditRepository audit;
  private final UserRepository users;
  private final AiAssistService ai;
  public TicketService(TicketRepository tickets, CommentRepository comments, AuditRepository audit,
                       UserRepository users, AiAssistService ai) {
    this.tickets = tickets; this.comments = comments; this.audit = audit; this.users = users; this.ai = ai;
  }

  public AppUser requireUser(String email) {
    return users.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
  }

  public Ticket create(AppUser customer, Dtos.CreateTicketRequest req) {
    var classification = ai.classify(req.title(), req.description());
    Ticket t = new Ticket();
    t.setTitle(req.title().strip());
    t.setDescription(req.description().strip());
    t.setCustomer(customer);
    t.setCategory(req.category() != null ? req.category() : classification.category());
    t.setPriority(req.priority() != null ? req.priority() : classification.priority());
    t.setSlaDueAt(SlaPolicy.dueAt(t.getPriority(), Instant.now()));
    t.setAiSummary(ai.summarize(req.title(), req.description()));
    t.setAiSuggestedReply(ai.suggestReply(t.getCategory(), customer.getName()));
    Ticket saved = tickets.save(t);
    audit.save(new AuditEvent(saved, customer.getEmail(), "CREATED",
        "category=" + saved.getCategory() + " priority=" + saved.getPriority()
        + " aiConfidence=" + classification.confidence()));
    return saved;
  }

  @Transactional(readOnly = true)
  public List<Ticket> list(AppUser actor, Enums.Status status, Enums.Priority priority,
                           Enums.Category category, Long assigneeId, String q) {
    Long customerId = actor.getRole() == Enums.Role.CUSTOMER ? actor.getId() : null;
    return tickets.search(status, priority, category, customerId, assigneeId,
        q == null || q.isBlank() ? null : q.strip());
  }

  @Transactional(readOnly = true)
  public Ticket getVisible(AppUser actor, Long id) {
    Ticket t = tickets.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
    if (actor.getRole() == Enums.Role.CUSTOMER && !t.getCustomer().getId().equals(actor.getId())) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found");
    }
    return t;
  }

  public Ticket update(AppUser actor, Long id, Dtos.UpdateTicketRequest req) {
    if (actor.getRole() == Enums.Role.CUSTOMER) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customers cannot update ticket workflow");
    }
    Ticket t = getVisible(actor, id);
    List<String> changes = new ArrayList<>();
    if (req.status() != null && req.status() != t.getStatus()) {
      changes.add("status " + t.getStatus() + "->" + req.status());
      t.setStatus(req.status());
      if (req.status() == Enums.Status.RESOLVED || req.status() == Enums.Status.CLOSED) {
        if (t.getResolvedAt() == null) t.setResolvedAt(Instant.now());
      } else {
        t.setResolvedAt(null);
      }
    }
    if (req.priority() != null && req.priority() != t.getPriority()) {
      changes.add("priority " + t.getPriority() + "->" + req.priority());
      t.setPriority(req.priority());
      t.setSlaDueAt(SlaPolicy.dueAt(req.priority(), t.getCreatedAt()));
    }
    if (req.category() != null && req.category() != t.getCategory()) {
      changes.add("category " + t.getCategory() + "->" + req.category());
      t.setCategory(req.category());
      t.setAiSuggestedReply(ai.suggestReply(req.category(), t.getCustomer().getName()));
    }
    if (req.assigneeId() != null) {
      AppUser assignee = users.findById(req.assigneeId())
          .filter(u -> u.getRole() != Enums.Role.CUSTOMER)
          .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assignee must be an agent or admin"));
      changes.add("assignee -> " + assignee.getEmail());
      t.setAssignee(assignee);
      if (t.getStatus() == Enums.Status.OPEN) t.setStatus(Enums.Status.IN_PROGRESS);
    }
    Ticket saved = tickets.save(t);
    if (!changes.isEmpty()) {
      audit.save(new AuditEvent(saved, actor.getEmail(), "UPDATED", String.join(", ", changes)));
    }
    return saved;
  }

  public TicketComment addComment(AppUser actor, Long ticketId, Dtos.CommentRequest req) {
    Ticket t = getVisible(actor, ticketId);
    boolean internal = req.internalNote() && actor.getRole() != Enums.Role.CUSTOMER;
    TicketComment saved = comments.save(new TicketComment(t, actor, req.body().strip(), internal));
    audit.save(new AuditEvent(t, actor.getEmail(), internal ? "INTERNAL_NOTE" : "COMMENT", "commentId=" + saved.getId()));
    return saved;
  }

  @Transactional(readOnly = true)
  public List<TicketComment> commentsFor(AppUser actor, Long ticketId) {
    getVisible(actor, ticketId);
    return comments.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
        .filter(c -> actor.getRole() != Enums.Role.CUSTOMER || !c.isInternalNote())
        .toList();
  }

  @Transactional(readOnly = true)
  public List<AuditEvent> auditFor(AppUser actor, Long ticketId) {
    getVisible(actor, ticketId);
    if (actor.getRole() == Enums.Role.CUSTOMER) return List.of();
    return audit.findByTicketIdOrderByCreatedAtAsc(ticketId);
  }

  @Transactional(readOnly = true)
  public Dtos.StatsResponse stats(AppUser actor) {
    List<Ticket> all = list(actor, null, null, null, null, null);
    return new Dtos.StatsResponse(all.size(),
        all.stream().filter(t -> t.getStatus() == Enums.Status.OPEN).count(),
        all.stream().filter(t -> t.getStatus() == Enums.Status.IN_PROGRESS).count(),
        all.stream().filter(t -> t.getStatus() == Enums.Status.RESOLVED || t.getStatus() == Enums.Status.CLOSED).count(),
        all.stream().filter(Ticket::isSlaBreached).count());
  }
}
