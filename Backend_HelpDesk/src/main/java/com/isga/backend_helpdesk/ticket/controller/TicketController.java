package com.isga.backend_helpdesk.ticket.controller;

import com.isga.backend_helpdesk.auth.DemoSessionService;
import com.isga.backend_helpdesk.shared.enums.StatutTicket;
import com.isga.backend_helpdesk.ticket.dto.*;
import com.isga.backend_helpdesk.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    public static final String ACTEUR = "Authorization";
    private final TicketService service;
    private final DemoSessionService sessions;
    public TicketController(TicketService service, DemoSessionService sessions) {
        this.service = service;
        this.sessions = sessions;
    }
    @GetMapping public List<TicketResponse> lister(@RequestParam(required=false) StatutTicket statut,
            @RequestHeader(value=ACTEUR, required=false) String token) { return service.lister(statut, sessions.email(token)); }
    @GetMapping("/notifications") public long notifications(@RequestHeader(value=ACTEUR, required=false) String token) {
        return service.notifications(sessions.email(token));
    }
    @GetMapping("/techniciens") public List<TicketService.TechnicienChoix> techniciens(
            @RequestHeader(value=ACTEUR, required=false) String token) {
        return service.techniciensDisponibles(sessions.email(token));
    }
    @GetMapping("/{id}") public TicketResponse obtenir(@PathVariable Long id, @RequestHeader(value=ACTEUR, required=false) String token) {
        return service.obtenir(id, sessions.email(token));
    }
    @PostMapping public ResponseEntity<TicketResponse> creer(@Valid @RequestBody TicketRequest d,
            @RequestHeader(value=ACTEUR, required=false) String token) {
        var r = service.creer(d, sessions.email(token));
        return ResponseEntity.created(URI.create("/api/tickets/" + r.id())).body(r);
    }
    @PutMapping("/{id}") public TicketResponse modifier(@PathVariable Long id, @Valid @RequestBody TicketRequest d,
            @RequestHeader(value=ACTEUR, required=false) String token) { return service.modifier(id, d, sessions.email(token)); }
    @PostMapping("/{id}/accepter") public TicketResponse accepter(@PathVariable Long id, @RequestHeader(value=ACTEUR, required=false) String token) {
        return service.accepter(id, sessions.email(token));
    }
    @PostMapping("/{id}/refuser") public TicketResponse refuser(@PathVariable Long id, @RequestHeader(value=ACTEUR, required=false) String token) {
        return service.refuser(id, sessions.email(token));
    }
    @PostMapping("/{id}/resoudre") public TicketResponse resoudre(@PathVariable Long id, @Valid @RequestBody TraitementRequest d,
            @RequestHeader(value=ACTEUR, required=false) String token) { return service.resoudre(id, d, sessions.email(token)); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> supprimer(@PathVariable Long id, @RequestHeader(value=ACTEUR, required=false) String token) {
        service.supprimer(id, sessions.email(token));
        return ResponseEntity.noContent().build();
    }
}
