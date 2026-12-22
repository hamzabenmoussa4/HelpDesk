package com.isga.backend_helpdesk.ticket.repository;

import com.isga.backend_helpdesk.shared.enums.StatutTicket;
import com.isga.backend_helpdesk.ticket.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Étape persistance : accès aux tickets avec leurs catégories et utilisateurs. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> trouverPourTraitement(@Param("id") Long id);
    List<Ticket> findAllByOrderByDateCreationDesc();
    List<Ticket> findByStatutOrderByDateCreationDesc(StatutTicket statut);
}
