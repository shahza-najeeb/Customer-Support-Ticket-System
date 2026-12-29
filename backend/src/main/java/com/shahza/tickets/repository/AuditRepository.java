package com.shahza.tickets.repository;
import com.shahza.tickets.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AuditRepository extends JpaRepository<AuditEvent, Long> {
  List<AuditEvent> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
