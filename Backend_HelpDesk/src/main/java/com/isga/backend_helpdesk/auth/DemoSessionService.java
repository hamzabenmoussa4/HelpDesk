package com.isga.backend_helpdesk.auth;

import com.isga.backend_helpdesk.shared.enums.RoleUtilisateur;
import com.isga.backend_helpdesk.user.entity.Utilisateur;
import com.isga.backend_helpdesk.user.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Sessions locales de démonstration. Les comptes de test sont publics dans l’interface. */
@Service
public class DemoSessionService {
    private final UtilisateurRepository utilisateurs;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, String> motsDePasse = Map.of(
            "demandeur@helpdesk.local", "Demandeur123!",
            "technicien@helpdesk.local", "Technicien123!",
            "admin@helpdesk.local", "Admin123!");
    private record Session(String email, Instant expiration) {}
    public record Reponse(String token, String email, String nomComplet, RoleUtilisateur role) {}

    public DemoSessionService(UtilisateurRepository utilisateurs) { this.utilisateurs = utilisateurs; }

    public Reponse connecter(String email, String motDePasse, boolean resterConnecte) {
        String normalise = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        if (!motsDePasse.containsKey(normalise) || !motsDePasse.get(normalise).equals(motDePasse)) throw refuse();
        var u = utilisateurActif(normalise);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();
        sessions.entrySet().removeIf(e -> !e.getValue().expiration().isAfter(now));
        sessions.put(token, new Session(normalise, now.plus(resterConnecte ? Duration.ofDays(7) : Duration.ofHours(12))));
        return new Reponse(token, u.getEmail(), u.getPrenom() + " " + u.getNom(), u.getRole());
    }

    public String email(String authorization) {
        String token = extraire(authorization);
        Session session = sessions.get(token);
        if (session == null || !session.expiration().isAfter(Instant.now())) {
            sessions.remove(token);
            throw refuse();
        }
        return utilisateurActif(session.email()).getEmail();
    }

    public void verifierAdmin(String authorization) {
        if (utilisateurActif(email(authorization)).getRole() != RoleUtilisateur.ADMINISTRATEUR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé aux administrateurs.");
        }
    }

    public void deconnecter(String authorization) { sessions.remove(extraire(authorization)); }

    private String extraire(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) throw refuse();
        return authorization.substring(7);
    }

    private Utilisateur utilisateurActif(String email) {
        return utilisateurs.findByEmailIgnoreCase(email).filter(Utilisateur::isActif).orElseThrow(this::refuse);
    }

    private ResponseStatusException refuse() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session ou identifiants invalides.");
    }
}
