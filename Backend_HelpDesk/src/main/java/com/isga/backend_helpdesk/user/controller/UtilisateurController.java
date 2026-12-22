package com.isga.backend_helpdesk.user.controller;

import com.isga.backend_helpdesk.shared.enums.RoleUtilisateur;
import com.isga.backend_helpdesk.user.dto.*;
import com.isga.backend_helpdesk.user.service.UtilisateurService;
import com.isga.backend_helpdesk.auth.DemoSessionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

/** Étape API MVC : reçoit les requêtes HTTP et délègue au service utilisateur. */
@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {
    private final UtilisateurService service;
    private final DemoSessionService sessions;
    public UtilisateurController(UtilisateurService service, DemoSessionService sessions) { this.service = service; this.sessions = sessions; }
    @GetMapping public List<UtilisateurResponse> lister(@RequestParam(required=false) Boolean actif, @RequestParam(required=false) String role, @RequestHeader(value="Authorization", required=false) String token) { sessions.verifierAdmin(token); return service.lister(actif, RoleUtilisateur.depuis(role)); }
    @GetMapping("/{id}") public UtilisateurResponse obtenir(@PathVariable Long id, @RequestHeader(value="Authorization", required=false) String token) { sessions.verifierAdmin(token); return service.obtenir(id); }
    @PostMapping public ResponseEntity<UtilisateurResponse> creer(@Valid @RequestBody UtilisateurRequest d, @RequestHeader(value="Authorization", required=false) String token) {
        sessions.verifierAdmin(token);
        UtilisateurResponse r = service.creer(d); return ResponseEntity.created(URI.create("/api/utilisateurs/" + r.id())).body(r);
    }
    @PutMapping("/{id}") public UtilisateurResponse modifier(@PathVariable Long id, @Valid @RequestBody UtilisateurRequest d, @RequestHeader(value="Authorization", required=false) String token) { sessions.verifierAdmin(token); return service.modifier(id, d); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> supprimer(@PathVariable Long id, @RequestHeader(value="Authorization", required=false) String token) { sessions.verifierAdmin(token); service.supprimer(id); return ResponseEntity.noContent().build(); }
}
