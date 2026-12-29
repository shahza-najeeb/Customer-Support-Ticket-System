package com.shahza.tickets.repository;
import com.shahza.tickets.domain.TicketComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CommentRepository extends JpaRepository<TicketComment, Long> {
  List<TicketComment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
