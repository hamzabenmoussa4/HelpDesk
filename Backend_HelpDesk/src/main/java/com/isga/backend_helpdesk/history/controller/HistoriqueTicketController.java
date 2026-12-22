package com.isga.backend_helpdesk.history.controller;

import com.isga.backend_helpdesk.auth.DemoSessionService;
import com.isga.backend_helpdesk.history.dto.HistoriqueResponse;
import com.isga.backend_helpdesk.history.service.HistoriqueTicketService;
import com.isga.backend_helpdesk.ticket.controller.TicketController;
import com.isga.backend_helpdesk.ticket.service.TicketService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/tickets/{ticketId}/historique")
public class HistoriqueTicketController {
    private final HistoriqueTicketService service;
    private final TicketService tickets;
    private final DemoSessionService sessions;
    public HistoriqueTicketController(HistoriqueTicketService service, TicketService tickets, DemoSessionService sessions) {
        this.service = service;
        this.tickets = tickets;
        this.sessions = sessions;
    }
    @GetMapping public List<HistoriqueResponse> lister(@PathVariable Long ticketId, @RequestHeader(value=TicketController.ACTEUR, required=false) String token) {
        tickets.obtenir(ticketId, sessions.email(token));
        return service.lister(ticketId);
    }
}
