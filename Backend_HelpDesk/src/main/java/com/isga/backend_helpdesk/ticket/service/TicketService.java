package com.isga.backend_helpdesk.ticket.service;

import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.common.exception.ResourceNotFoundException;
import com.isga.backend_helpdesk.history.entity.HistoriqueTicket;
import com.isga.backend_helpdesk.history.repository.HistoriqueTicketRepository;
import com.isga.backend_helpdesk.shared.enums.RoleUtilisateur;
import com.isga.backend_helpdesk.shared.enums.StatutTicket;
import com.isga.backend_helpdesk.ticket.dto.*;
import com.isga.backend_helpdesk.ticket.entity.Ticket;
import com.isga.backend_helpdesk.ticket.repository.TicketRepository;
import com.isga.backend_helpdesk.material.entity.Materiel;
import com.isga.backend_helpdesk.material.repository.MaterielRepository;
import com.isga.backend_helpdesk.user.entity.Utilisateur;
import com.isga.backend_helpdesk.user.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TicketService {
    private final TicketRepository tickets;
    private final CategorieRepository categories;
    private final UtilisateurRepository utilisateurs;
    private final HistoriqueTicketRepository historiques;
    private final MaterielRepository materiels;

    public TicketService(TicketRepository tickets, CategorieRepository categories,
                         UtilisateurRepository utilisateurs, HistoriqueTicketRepository historiques,
                         MaterielRepository materiels) {
        this.tickets = tickets;
        this.categories = categories;
        this.utilisateurs = utilisateurs;
        this.historiques = historiques;
        this.materiels = materiels;
    }

    // L’identité provient de la session de démonstration Angular.
    public Utilisateur acteur(String email) {
        return utilisateurs.findByEmailIgnoreCase(email)
                .filter(Utilisateur::isActif)
                .orElseThrow(() -> interdit("Compte de démonstration introuvable ou inactif."));
    }

    public List<TicketResponse> lister(StatutTicket statut, String email) {
        var acteur = acteur(email);
        var liste = statut == null ? tickets.findAllByOrderByDateCreationDesc()
                : tickets.findByStatutOrderByDateCreationDesc(statut);
        return liste.stream().filter(t -> visible(t, acteur)).map(this::reponse).toList();
    }

    public TicketResponse obtenir(Long id, String email) {
        var t = trouver(id);
        verifierVisible(t, acteur(email));
        return reponse(t);
    }

    @Transactional
    public TicketResponse creer(TicketRequest d, String email) {
        var acteur = acteur(email);
        if (acteur.getRole() == RoleUtilisateur.TECHNICIEN) throw interdit("Un technicien ne peut pas créer de ticket.");
        var t = new Ticket(d.titre().trim(), d.description().trim(), d.priorite(), categorie(d.categorieId()), acteur);
        t.setMateriel(materiel(d.materielId(), d.categorieId()));
        t.setTechniciensCibles(cibles(d.techniciensCiblesIds()));
        return reponse(tickets.save(t));
    }

    @Transactional
    public TicketResponse modifier(Long id, TicketRequest d, String email) {
        var t = verrouiller(id);
        verifierModification(t, acteur(email));
        t.setTitre(d.titre().trim());
        t.setDescription(d.description().trim());
        t.setPriorite(d.priorite());
        t.setCategorie(categorie(d.categorieId()));
        t.setMateriel(materiel(d.materielId(), d.categorieId()));
        t.setTechniciensCibles(cibles(d.techniciensCiblesIds()));
        return reponse(tickets.save(t));
    }

    @Transactional
    public TicketResponse accepter(Long id, String email) {
        var t = verrouiller(id);
        var tech = technicien(email);
        verifierOuvert(t, tech);
        if (!t.getTechniciensCibles().isEmpty() && t.getTechniciensCibles().stream().noneMatch(u -> u.getId().equals(tech.getId()))) {
            throw interdit("Ce ticket est adressé à d’autres techniciens.");
        }
        t.setTechnicienAssigne(tech);
        t.setStatut(StatutTicket.EN_COURS);
        t.setDateDebut(LocalDateTime.now());
        tracer("ACCEPTATION", "NOUVEAU", "EN_COURS", null, t, tech);
        return reponse(tickets.save(t));
    }

    @Transactional
    public TicketResponse refuser(Long id, String email) {
        var t = verrouiller(id);
        var tech = technicien(email);
        verifierOuvert(t, tech);
        tracer("REFUS", null, null, "Ticket laissé disponible pour les autres techniciens.", t, tech);
        return reponse(t);
    }

    @Transactional
    public TicketResponse resoudre(Long id, TraitementRequest d, String email) {
        var t = verrouiller(id);
        var tech = technicien(email);
        if (t.getStatut() != StatutTicket.EN_COURS || t.getTechnicienAssigne() == null
                || !t.getTechnicienAssigne().getId().equals(tech.getId())) {
            throw interdit("Seul le technicien affecté peut résoudre ce ticket en cours.");
        }
        t.setStatut(StatutTicket.RESOLU);
        t.setDateResolution(LocalDateTime.now());
        tracer("RESOLUTION", "EN_COURS", "RESOLU", d == null ? null : d.compteRendu(), t, tech);
        return reponse(tickets.save(t));
    }

    @Transactional
    public void supprimer(Long id, String email) {
        var t = verrouiller(id);
        verifierModification(t, acteur(email));
        if (historiques.existsByTicketId(id)) throw new IllegalStateException("Ce ticket possède un historique.");
        tickets.delete(t);
    }

    private boolean ouvert(Ticket t) {
        return (t.getStatut() == StatutTicket.NOUVEAU || t.getStatut() == StatutTicket.EN_ATTENTE)
                && t.getTechnicienAssigne() == null;
    }

    private boolean refusePar(Ticket t, Utilisateur u) {
        return historiques.existsByTicketIdAndActeurIdAndTypeEvenement(t.getId(), u.getId(), "REFUS");
    }

    private boolean visible(Ticket t, Utilisateur u) {
        if (u.getRole() == RoleUtilisateur.ADMINISTRATEUR) return true;
        if (u.getRole() == RoleUtilisateur.TECHNICIEN) {
        return (ouvert(t) && !refusePar(t, u)
                    && (t.getTechniciensCibles().isEmpty() || t.getTechniciensCibles().stream().anyMatch(c -> c.getId().equals(u.getId()))))
                    || (t.getTechnicienAssigne() != null && t.getTechnicienAssigne().getId().equals(u.getId()));
        }
        return t.getDemandeur().getId().equals(u.getId());
    }

    public void verifierVisible(Ticket t, Utilisateur u) {
        if (!visible(t, u)) throw interdit("Accès à ce ticket refusé.");
    }

    private void verifierOuvert(Ticket t, Utilisateur tech) {
        if (!ouvert(t) || refusePar(t, tech)) throw new IllegalStateException("Ce ticket n’est plus disponible.");
        if (!t.getTechniciensCibles().isEmpty()
                && t.getTechniciensCibles().stream().noneMatch(c -> c.getId().equals(tech.getId()))) {
            throw interdit("Ce ticket est adressé à d’autres techniciens.");
        }
    }

    private void verifierModification(Ticket t, Utilisateur u) {
        if (!ouvert(t) || u.getRole() == RoleUtilisateur.TECHNICIEN
                || (u.getRole() != RoleUtilisateur.ADMINISTRATEUR && !t.getDemandeur().getId().equals(u.getId()))) {
            throw interdit("Modification réservée à l’auteur ou à l’administrateur avant prise en charge.");
        }
    }

    private Utilisateur technicien(String email) {
        var u = acteur(email);
        if (u.getRole() != RoleUtilisateur.TECHNICIEN) throw interdit("Action réservée au technicien.");
        return u;
    }

    private Categorie categorie(Long id) {
        var c = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable."));
        if (!c.isActive()) throw new IllegalArgumentException("La catégorie est inactive.");
        return c;
    }

    private Materiel materiel(Long id, Long categorieId) {
        var m = materiels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Matériel introuvable."));
        if (!m.getCategorie().getId().equals(categorieId)) throw new IllegalArgumentException("Le matériel ne correspond pas à la catégorie choisie.");
        return m;
    }

    private List<Utilisateur> cibles(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return new java.util.ArrayList<>();
        var resultat = ids.stream().distinct().map(this::utilisateurParId).toList();
        if (resultat.stream().anyMatch(u -> u.getRole() != RoleUtilisateur.TECHNICIEN)) {
            throw new IllegalArgumentException("Les destinataires doivent être des techniciens.");
        }
        return new java.util.ArrayList<>(resultat);
    }

    private Utilisateur utilisateurParId(Long id) {
        var u = utilisateurs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Technicien introuvable."));
        if (!u.isActif()) throw new IllegalArgumentException("Un technicien inactif ne peut pas être ciblé.");
        return u;
    }

    public long notifications(String email) {
        var u = acteur(email);
        return tickets.findAllByOrderByDateCreationDesc().stream().filter(t -> {
            if (u.getRole() == RoleUtilisateur.TECHNICIEN)
                return ouvert(t) && !refusePar(t,u)
                        && (t.getTechniciensCibles().isEmpty() || t.getTechniciensCibles().stream().anyMatch(c -> c.getId().equals(u.getId())));
            return u.getRole() == RoleUtilisateur.DEMANDEUR && t.getDemandeur().getId().equals(u.getId())
                    && t.getStatut() == StatutTicket.EN_COURS && t.getTechnicienAssigne() != null;
        }).count();
    }

    public record TechnicienChoix(Long id, String nomComplet) {}
    public List<TechnicienChoix> techniciensDisponibles(String email) {
        var u = acteur(email);
        if (u.getRole() == RoleUtilisateur.TECHNICIEN) throw interdit("Action réservée aux utilisateurs et administrateurs.");
        return utilisateurs.findByRoleAndActifOrderByNomAscPrenomAsc(RoleUtilisateur.TECHNICIEN, true)
                .stream().map(t -> new TechnicienChoix(t.getId(), t.getPrenom() + " " + t.getNom())).toList();
    }

    private Ticket trouver(Long id) {
        return tickets.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket introuvable."));
    }

    private Ticket verrouiller(Long id) {
        return tickets.trouverPourTraitement(id).orElseThrow(() -> new ResourceNotFoundException("Ticket introuvable."));
    }

    private ResponseStatusException interdit(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }

    private void tracer(String type, String avant, String apres, String commentaire, Ticket t, Utilisateur u) {
        historiques.save(new HistoriqueTicket(type, avant, apres, commentaire, t, u));
    }

    private TicketResponse reponse(Ticket t) {
        var auteur = t.getDemandeur();
        var tech = t.getTechnicienAssigne();
        var materiel = t.getMateriel();
        return new TicketResponse(t.getId(), t.getTitre(), t.getDescription(), t.getPriorite(), t.getStatut(),
                t.getDateCreation(), t.getDateMiseAJour(), t.getDateResolution(), t.getCategorie().getId(),
                t.getCategorie().getNom(), auteur.getId(), auteur.getPrenom() + " " + auteur.getNom(),
                tech == null ? null : tech.getId(), tech == null ? null : tech.getPrenom() + " " + tech.getNom(),
                t.getDateDebut(), materiel == null ? null : materiel.getId(), materiel == null ? null : materiel.getNom(),
                t.getTechniciensCibles().stream().map(Utilisateur::getId).toList());
    }
}
