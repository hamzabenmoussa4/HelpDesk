package com.isga.backend_helpdesk.ticket.dto;

import com.isga.backend_helpdesk.shared.enums.Priorite;
import com.isga.backend_helpdesk.shared.enums.StatutTicket;
import java.time.LocalDateTime;
import java.util.List;

/** Étape API : résume le ticket et expose ses relations sous forme d'identifiants. */
public record TicketResponse(Long id, String titre, String description, Priorite priorite,
        StatutTicket statut, LocalDateTime dateCreation, LocalDateTime dateMiseAJour,
        LocalDateTime dateResolution, Long categorieId, String categorieNom,
        Long utilisateurId, String utilisateurNom, Long technicienAssigneId, String technicienNom,
        LocalDateTime dateDebut, Long materielId, String materielNom, List<Long> techniciensCiblesIds) {}
