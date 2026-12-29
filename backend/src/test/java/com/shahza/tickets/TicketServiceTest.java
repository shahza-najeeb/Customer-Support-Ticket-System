package com.shahza.tickets;
import com.shahza.tickets.domain.*;
import com.shahza.tickets.repository.*;
import com.shahza.tickets.service.*;
import com.shahza.tickets.web.Dtos;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
  @Mock TicketRepository tickets;
  @Mock CommentRepository comments;
  @Mock AuditRepository audit;
  @Mock UserRepository users;
  TicketService service;
  AppUser customer, agent;
  @BeforeEach void setUp() {
    service = new TicketService(tickets, comments, audit, users, new AiAssistService(false));
    customer = new AppUser("Demo Customer", "customer@demo.local", "x", Enums.Role.CUSTOMER);
    agent = new AppUser("Asha Agent", "agent@demo.local", "x", Enums.Role.AGENT);
  }
  @Test void createAutoClassifiesAndSetsSla() {
    when(tickets.save(any())).thenAnswer(i -> i.getArgument(0));
    Ticket t = service.create(customer, new Dtos.CreateTicketRequest(
        "Refund for duplicate charge", "Invoice charged twice, payment refund needed", null, null));
    assertEquals(Enums.Category.BILLING, t.getCategory());
    assertNotNull(t.getSlaDueAt());
    assertNotNull(t.getAiSummary());
    assertNotNull(t.getAiSuggestedReply());
    verify(audit).save(any());
  }
  @Test void customerCannotUpdateWorkflow() {
    assertThrows(ResponseStatusException.class, () ->
        service.update(customer, 1L, new Dtos.UpdateTicketRequest(Enums.Status.RESOLVED, null, null, null)));
  }
  @Test void resolveSetsResolvedAt() {
    Ticket t = new Ticket(); t.setCustomer(customer); t.setTitle("x"); t.setDescription("y");
    when(tickets.findById(1L)).thenReturn(Optional.of(t));
    when(tickets.save(any())).thenAnswer(i -> i.getArgument(0));
    Ticket updated = service.update(agent, 1L,
        new Dtos.UpdateTicketRequest(Enums.Status.RESOLVED, null, null, null));
    assertEquals(Enums.Status.RESOLVED, updated.getStatus());
    assertNotNull(updated.getResolvedAt());
  }
  @Test void slaWindowsByPriority() {
    assertEquals(4, SlaPolicy.windowFor(Enums.Priority.URGENT).toHours());
    assertEquals(72, SlaPolicy.windowFor(Enums.Priority.LOW).toHours());
  }
}
