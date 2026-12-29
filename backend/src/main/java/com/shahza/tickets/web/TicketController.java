package com.shahza.tickets.web;
import com.shahza.tickets.domain.*;
import com.shahza.tickets.repository.UserRepository;
import com.shahza.tickets.service.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api")
public class TicketController {
  private final TicketService service;
  private final AiAssistService ai;
  private final UserRepository users;
  public TicketController(TicketService service, AiAssistService ai, UserRepository users) {
    this.service = service; this.ai = ai; this.users = users;
  }
  private AppUser actor(Authentication auth) { return service.requireUser(auth.getName()); }

  @PostMapping("/tickets")
  public ResponseEntity<Dtos.TicketResponse> create(Authentication auth,
      @Valid @RequestBody Dtos.CreateTicketRequest req) {
    Ticket t = service.create(actor(auth), req);
    return ResponseEntity.status(HttpStatus.CREATED).body(detail(auth, t));
  }
  @GetMapping("/tickets")
  public List<Dtos.TicketResponse> list(Authentication auth,
      @RequestParam(required = false) Enums.Status status,
      @RequestParam(required = false) Enums.Priority priority,
      @RequestParam(required = false) Enums.Category category,
      @RequestParam(required = false) Long assigneeId,
      @RequestParam(required = false) String q) {
    return service.list(actor(auth), status, priority, category, assigneeId, q)
        .stream().map(Dtos.TicketResponse::summary).toList();
  }
  @GetMapping("/tickets/{id}")
  public Dtos.TicketResponse get(Authentication auth, @PathVariable Long id) {
    return detail(auth, service.getVisible(actor(auth), id));
  }
  @PatchMapping("/tickets/{id}")
  @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
  public Dtos.TicketResponse update(Authentication auth, @PathVariable Long id,
      @Valid @RequestBody Dtos.UpdateTicketRequest req) {
    return detail(auth, service.update(actor(auth), id, req));
  }
  @PostMapping("/tickets/{id}/comments")
  public ResponseEntity<Dtos.CommentResponse> comment(Authentication auth, @PathVariable Long id,
      @Valid @RequestBody Dtos.CommentRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(Dtos.CommentResponse.of(service.addComment(actor(auth), id, req)));
  }
  @GetMapping("/tickets/stats")
  public Dtos.StatsResponse stats(Authentication auth) { return service.stats(actor(auth)); }

  @GetMapping("/agents")
  @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
  public List<Dtos.UserResponse> agents() {
    return users.findByRole(Enums.Role.AGENT).stream().map(Dtos.UserResponse::of).toList();
  }

  /** Preview AI classification before creating a ticket. */
  @PostMapping("/ai/classify")
  public Dtos.ClassifyResponse classify(@Valid @RequestBody Dtos.ClassifyRequest req) {
    var c = ai.classify(req.title(), req.description());
    return new Dtos.ClassifyResponse(c.category(), c.priority(), c.confidence(),
        ai.summarize(req.title(), req.description()), ai.suggestReply(c.category(), null));
  }

  private Dtos.TicketResponse detail(Authentication auth, Ticket t) {
    AppUser actor = actor(auth);
    return Dtos.TicketResponse.of(t,
        service.commentsFor(actor, t.getId()).stream().map(Dtos.CommentResponse::of).toList(),
        service.auditFor(actor, t.getId()).stream().map(Dtos.AuditResponse::of).toList());
  }
}
