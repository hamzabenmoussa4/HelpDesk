package com.isga.backend_helpdesk.ticket;

import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.history.entity.HistoriqueTicket;
import com.isga.backend_helpdesk.history.repository.HistoriqueTicketRepository;
import com.isga.backend_helpdesk.shared.enums.RoleUtilisateur;
import com.isga.backend_helpdesk.shared.enums.StatutTicket;
import com.isga.backend_helpdesk.ticket.dto.TraitementRequest;
import com.isga.backend_helpdesk.ticket.repository.TicketRepository;
import com.isga.backend_helpdesk.ticket.service.TicketService;
import com.isga.backend_helpdesk.ticket.entity.Ticket;
import com.isga.backend_helpdesk.user.entity.Utilisateur;
import com.isga.backend_helpdesk.user.repository.UtilisateurRepository;
import com.isga.backend_helpdesk.material.repository.MaterielRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketWorkflowTest {
    private final TicketRepository tickets = mock(TicketRepository.class);
    private final UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
    private final HistoriqueTicketRepository historiques = mock(HistoriqueTicketRepository.class);
    private final TicketService service = new TicketService(tickets, mock(CategorieRepository.class), utilisateurs, historiques, mock(MaterielRepository.class));
    private final Utilisateur tech = mock(Utilisateur.class);
    private final Ticket ticket = mock(Ticket.class);

    @BeforeEach
    void preparer() {
        when(tech.isActif()).thenReturn(true);
        when(tech.getRole()).thenReturn(RoleUtilisateur.TECHNICIEN);
        when(tech.getId()).thenReturn(1L);
        when(utilisateurs.findByEmailIgnoreCase("tech@test.local")).thenReturn(Optional.of(tech));
        when(tickets.trouverPourTraitement(2L)).thenReturn(Optional.of(ticket));
        when(ticket.getCategorie()).thenReturn(mock(Categorie.class));
        when(ticket.getDemandeur()).thenReturn(tech);
        when(tickets.save(ticket)).thenReturn(ticket);
    }

    @Test
    void technicienNeCreePasDeTicket() {
        assertThrows(ResponseStatusException.class, () -> service.creer(null, "tech@test.local"));
    }

    @Test
    void accepterAffecteLeTicket() {
        when(ticket.getStatut()).thenReturn(StatutTicket.NOUVEAU);
        service.accepter(2L, "tech@test.local");
        verify(ticket).setTechnicienAssigne(tech);
        verify(ticket).setStatut(StatutTicket.EN_COURS);
        verify(historiques).save(any(HistoriqueTicket.class));
    }

    @Test
    void refuseNeChangePasLeStatut() {
        when(ticket.getStatut()).thenReturn(StatutTicket.NOUVEAU);
        when(ticket.getId()).thenReturn(2L);
        service.refuser(2L, "tech@test.local");
        verify(ticket, never()).setStatut(any());
        verify(historiques).save(any(HistoriqueTicket.class));
    }

    @Test
    void seulLeTechnicienAffectePeutResoudre() {
        when(ticket.getStatut()).thenReturn(StatutTicket.EN_COURS);
        assertThrows(ResponseStatusException.class,
                () -> service.resoudre(2L, new TraitementRequest("Solution"), "tech@test.local"));
        verify(ticket, never()).setStatut(any());
    }

    @Test
    void unTechnicienNonCibleNePeutPasAccepter() {
        var autreTechnicien = mock(Utilisateur.class);
        when(autreTechnicien.getId()).thenReturn(8L);
        when(ticket.getStatut()).thenReturn(StatutTicket.NOUVEAU);
        when(ticket.getTechniciensCibles()).thenReturn(List.of(autreTechnicien));

        assertThrows(ResponseStatusException.class, () -> service.accepter(2L, "tech@test.local"));
        verify(ticket, never()).setTechnicienAssigne(any());
    }

    @Test
    void technicienAffecteResoutEtAjouteLeCompteRendu() {
        when(ticket.getStatut()).thenReturn(StatutTicket.EN_COURS);
        when(ticket.getTechnicienAssigne()).thenReturn(tech);
        when(ticket.getTechniciensCibles()).thenReturn(List.of());
        when(ticket.getCategorie()).thenReturn(new Categorie("Réseau", ""));

        service.resoudre(2L, new TraitementRequest("Routeur remplacé et connexion vérifiée."), "tech@test.local");

        verify(ticket).setStatut(StatutTicket.RESOLU);
        verify(ticket).setDateResolution(any());
        verify(historiques).save(argThat(h -> h.getTypeEvenement().equals("RESOLUTION")
                && h.getCommentaire().contains("Routeur remplacé")));
    }
}
