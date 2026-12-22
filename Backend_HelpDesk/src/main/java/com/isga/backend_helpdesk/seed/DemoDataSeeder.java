package com.isga.backend_helpdesk.seed;

import com.isga.backend_helpdesk.category.entity.Categorie;
import com.isga.backend_helpdesk.category.repository.CategorieRepository;
import com.isga.backend_helpdesk.material.entity.Materiel;
import com.isga.backend_helpdesk.material.repository.MaterielRepository;
import com.isga.backend_helpdesk.shared.enums.RoleUtilisateur;
import com.isga.backend_helpdesk.user.entity.Utilisateur;
import com.isga.backend_helpdesk.user.repository.UtilisateurRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {
    private final CategorieRepository categories;
    private final UtilisateurRepository utilisateurs;
    private final MaterielRepository materiels;

    public DemoDataSeeder(CategorieRepository categories, UtilisateurRepository utilisateurs, MaterielRepository materiels) {
        this.categories = categories;
        this.utilisateurs = utilisateurs;
        this.materiels = materiels;
    }

    private record CategorieSeed(String nom, String description, String image) {}
    private record UtilisateurSeed(String nom, String prenom, String email, RoleUtilisateur role) {}

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var exemples = new CategorieSeed[] {
            new CategorieSeed("Matériel informatique", "Postes de travail, écrans et périphériques.", "materiel"),
            new CategorieSeed("Réseau et connectivité", "Wi-Fi, Ethernet, VPN et accès Internet.", "reseau"),
            new CategorieSeed("Logiciels et applications", "Installation, mises à jour et erreurs applicatives.", "logiciels"),
            new CategorieSeed("Comptes et accès", "Droits, comptes et réinitialisation des accès.", "comptes"),
            new CategorieSeed("Messagerie", "Courriels, calendrier et boîtes partagées.", "messagerie"),
            new CategorieSeed("Impression et numérisation", "Imprimantes, scanners et files d’impression.", "impression"),
            new CategorieSeed("Sécurité informatique", "Alertes de sécurité et protection des postes.", "securite"),
            new CategorieSeed("Téléphonie", "Téléphones, appels et outils de communication.", "telephonie")
        };
        for (var exemple : exemples) {
            var chemin = "/images/categories/" + exemple.image() + ".svg";
            var categorie = categories.findByNomIgnoreCase(exemple.nom()).orElseGet(() -> {
                var nouvelle = new Categorie(exemple.nom(), exemple.description());
                nouvelle.setImagePath(chemin);
                return categories.save(nouvelle);
            });
            if (categorie.getImageData() == null && categorie.getImagePath() == null) {
                categorie.setImagePath(chemin);
                categories.save(categorie);
            }
        }

        String[][] exemplesMateriels = {
            {"Ordinateur portable", "Station d’accueil"},
            {"Routeur Wi-Fi", "Commutateur réseau"},
            {"Suite bureautique", "Outil de visioconférence"},
            {"Compte utilisateur", "Compte VPN"},
            {"Boîte de messagerie", "Calendrier partagé"},
            {"Imprimante réseau", "Scanner"},
            {"Poste sécurisé", "Clé d’authentification"},
            {"Téléphone fixe", "Casque USB"}
        };
        String[][] fichesTechniques = {
            {"Format : portable · Processeur : Intel Core i5 · Mémoire : 16 Go · Stockage : SSD 512 Go", "Compatibilité : USB-C · Sortie vidéo : HDMI · Alimentation : 90 W"},
            {"Wi-Fi : double bande 2,4/5 GHz · Sécurité : WPA2/WPA3 · Ports LAN : 4", "Ports : 24 × Gigabit Ethernet · Capacité : 48 Gbit/s · Administration : web"},
            {"Licence : utilisateur · Système : Windows 10/11 · Mises à jour : automatiques", "Audio/vidéo : HD · Connexion : Ethernet ou Wi-Fi · Partage d’écran : inclus"},
            {"Authentification : mot de passe · MFA : disponible · État : actif", "Protocole : SSL VPN · MFA : recommandé · Accès : distant"},
            {"Protocole : IMAP/SMTP · Capacité : 50 Go · Calendrier : intégré", "Accès : équipe · Protocole : Microsoft 365 · Partage : lecture/écriture"},
            {"Impression : couleur · Format : A4 · Connexion : Ethernet · Recto verso : oui", "Résolution : 600 dpi · Format : A4 · Connexion : USB"},
            {"Protection : antivirus actif · Chiffrement disque : activé · Pare-feu : actif", "Type : USB-A · Facteur : FIDO2 · MFA : requis"},
            {"Réseau : VoIP · Écran : 4,3 pouces · Alimentation : PoE", "Connexion : USB · Microphone : réduction du bruit · Commandes : volume et secret"}
        };
        for (int index = 0; index < exemples.length; index++) {
            var categorie = categories.findByNomIgnoreCase(exemples[index].nom()).orElseThrow();
            for (int materielIndex = 0; materielIndex < exemplesMateriels[index].length; materielIndex++) {
                String nom = exemplesMateriels[index][materielIndex];
                var existant = materiels.findByCategorieIdAndNomIgnoreCase(categorie.getId(), nom);
                var materiel = existant.orElseGet(() -> new Materiel(nom, "Matériel de test — " + nom.toLowerCase(), categorie));
                if (materiel.getFicheTechnique() == null || materiel.getFicheTechnique().isBlank()) {
                    materiel.setFicheTechnique(fichesTechniques[index][materielIndex]);
                }
                if (materiel.getImagePath() == null && materiel.getImageData() == null) {
                    materiel.setImagePath("/images/materiels/generique.svg");
                }
                if (existant.isEmpty() || materiel.getFicheTechnique() != null || materiel.getImagePath() != null) materiels.save(materiel);
            }
        }

        var comptes = new UtilisateurSeed[] {
            new UtilisateurSeed("Berrada", "Imane", "admin@helpdesk.local", RoleUtilisateur.ADMINISTRATEUR),
            new UtilisateurSeed("El Mansouri", "Yassine", "technicien@helpdesk.local", RoleUtilisateur.TECHNICIEN),
            new UtilisateurSeed("Benali", "Salma", "demandeur@helpdesk.local", RoleUtilisateur.DEMANDEUR),
            new UtilisateurSeed("Alaoui", "Nadia", "nadia.alaoui@helpdesk.local", RoleUtilisateur.TECHNICIEN),
            new UtilisateurSeed("Amrani", "Omar", "omar.amrani@helpdesk.local", RoleUtilisateur.DEMANDEUR),
            new UtilisateurSeed("Fassi", "Meriem", "meriem.fassi@helpdesk.local", RoleUtilisateur.DEMANDEUR)
        };
        for (var compte : comptes) {
            if (!utilisateurs.existsByEmailIgnoreCase(compte.email())) {
                utilisateurs.save(new Utilisateur(compte.nom(), compte.prenom(), compte.email(), compte.role()));
            }
        }
    }
}
