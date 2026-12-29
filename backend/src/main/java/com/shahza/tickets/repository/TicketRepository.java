package com.shahza.tickets.repository;
import com.shahza.tickets.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface TicketRepository extends JpaRepository<Ticket, Long> {
  @Query("select t from Ticket t where (:status is null or t.status = :status) " +
         "and (:priority is null or t.priority = :priority) " +
         "and (:category is null or t.category = :category) " +
         "and (:customerId is null or t.customer.id = :customerId) " +
         "and (:assigneeId is null or t.assignee.id = :assigneeId) " +
         "and (:q is null or lower(t.title) like lower(concat('%', :q, '%')) " +
         "     or lower(t.description) like lower(concat('%', :q, '%'))) " +
         "order by t.createdAt desc")
  List<Ticket> search(@Param("status") Enums.Status status,
                      @Param("priority") Enums.Priority priority,
                      @Param("category") Enums.Category category,
                      @Param("customerId") Long customerId,
                      @Param("assigneeId") Long assigneeId,
                      @Param("q") String q);
}
