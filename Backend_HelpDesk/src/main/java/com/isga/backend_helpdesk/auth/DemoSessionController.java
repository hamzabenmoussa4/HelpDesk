package com.isga.backend_helpdesk.auth;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/session")
public class DemoSessionController {
    private final DemoSessionService sessions;
    public DemoSessionController(DemoSessionService sessions) { this.sessions = sessions; }
    public record Connexion(String email, String motDePasse, boolean resterConnecte) {}
    @PostMapping public DemoSessionService.Reponse connecter(@RequestBody Connexion d) {
        return sessions.connecter(d.email(), d.motDePasse(), d.resterConnecte());
    }
    @DeleteMapping public void deconnecter(@RequestHeader(value="Authorization", required=false) String authorization) {
        sessions.deconnecter(authorization);
    }
}
