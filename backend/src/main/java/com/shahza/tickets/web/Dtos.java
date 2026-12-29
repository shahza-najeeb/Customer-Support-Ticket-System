package com.shahza.tickets.web;
import com.shahza.tickets.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
public final class Dtos {
  private Dtos() {}
  public record RegisterRequest(@NotBlank String name, @Email @NotBlank String email,
                                @Size(min = 8) String password) {}
  public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
  public record AuthResponse(String token, String name, String email, Enums.Role role) {}
  public record CreateTicketRequest(@NotBlank @Size(max = 200) String title,
                                    @NotBlank @Size(max = 4000) String description,
                                    Enums.Priority priority, Enums.Category category) {}
  public record UpdateTicketRequest(Enums.Status status, Enums.Priority priority,
                                    Enums.Category category, Long assigneeId) {}
  public record CommentRequest(@NotBlank @Size(max = 4000) String body, boolean internalNote) {}
  public record UserResponse(Long id, String name, String email, Enums.Role role) {
    public static UserResponse of(AppUser u) { return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole()); }
  }
  public record CommentResponse(Long id, String authorName, Enums.Role authorRole, String body,
                                boolean internalNote, Instant createdAt) {
    public static CommentResponse of(TicketComment c) {
      return new CommentResponse(c.getId(), c.getAuthor().getName(), c.getAuthor().getRole(),
          c.getBody(), c.isInternalNote(), c.getCreatedAt());
    }
  }
  public record AuditResponse(Long id, String actorEmail, String action, String detail, Instant createdAt) {
    public static AuditResponse of(AuditEvent a) {
      return new AuditResponse(a.getId(), a.getActorEmail(), a.getAction(), a.getDetail(), a.getCreatedAt());
    }
  }
  public record TicketResponse(Long id, String title, String description, Enums.Status status,
      Enums.Priority priority, Enums.Category category, UserResponse customer, UserResponse assignee,
      Instant slaDueAt, boolean slaBreached, String aiSummary, String aiSuggestedReply,
      Instant createdAt, Instant updatedAt,
      List<CommentResponse> comments, List<AuditResponse> audit) {
    public static TicketResponse of(Ticket t, List<CommentResponse> comments, List<AuditResponse> audit) {
      return new TicketResponse(t.getId(), t.getTitle(), t.getDescription(), t.getStatus(), t.getPriority(),
          t.getCategory(), UserResponse.of(t.getCustomer()),
          t.getAssignee() == null ? null : UserResponse.of(t.getAssignee()),
          t.getSlaDueAt(), t.isSlaBreached(), t.getAiSummary(), t.getAiSuggestedReply(),
          t.getCreatedAt(), t.getUpdatedAt(), comments, audit);
    }
    public static TicketResponse summary(Ticket t) { return of(t, List.of(), List.of()); }
  }
  public record ClassifyRequest(@NotBlank String title, @NotBlank String description) {}
  public record ClassifyResponse(Enums.Category category, Enums.Priority priority, double confidence,
                                 String summary, String suggestedReply) {}
  public record StatsResponse(long total, long open, long inProgress, long resolved, long slaBreached) {}
}
