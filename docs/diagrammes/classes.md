# Diagramme de classes métier

```mermaid
classDiagram
    class Utilisateur {
      +Long id
      +String nom
      +String prenom
      +String email
      +RoleUtilisateur role
      +boolean actif
    }
    class Categorie {
      +Long id
      +String nom
      +String description
      +boolean active
      +byte[] imageData
      +String imagePath
    }
    class Materiel {
      +Long id
      +String nom
      +String description
      +String ficheTechnique
      +byte[] imageData
      +String imagePath
    }
    class Ticket {
      +Long id
      +String titre
      +String description
      +Priorite priorite
      +StatutTicket statut
      +LocalDateTime dateCreation
      +LocalDateTime dateDebut
      +LocalDateTime dateResolution
    }
    class HistoriqueTicket {
      +Long id
      +String typeEvenement
      +String statutAvant
      +String statutApres
      +String commentaire
      +LocalDateTime dateEvenement
    }
    class DemoSessionService {
      +connecter(email, motDePasse, resterConnecte)
      +email(authorization)
      +deconnecter(authorization)
    }

    Categorie "1" --> "0..*" Materiel : contient
    Categorie "1" --> "0..*" Ticket : classe
    Utilisateur "1" --> "0..*" Ticket : demandeur
    Utilisateur "0..1" --> "0..*" Ticket : technicien assigné
    Ticket "0..*" --> "0..*" Utilisateur : techniciens cibles
    Materiel "0..1" --> "0..*" Ticket : matériel choisi
    Ticket "1" --> "0..*" HistoriqueTicket : journalise
    Utilisateur "1" --> "0..*" HistoriqueTicket : acteur
```

Les relations suivent les entités JPA du backend. Le lien ticket/matériel reste facultatif dans l’entité pour préserver les anciennes données; l’API exige un matériel à la création.

