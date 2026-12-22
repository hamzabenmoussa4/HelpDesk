# Diagramme de cas d’utilisation

```mermaid
flowchart LR
    Utilisateur([Utilisateur])
    Admin([Administrateur])
    Tech([Technicien])
    Auth([Se connecter])
    Ticket([Créer un ticket])
    Cible([Choisir catégorie, matériel et techniciens])
    Suivre([Consulter détails et notifications])
    Gerer([Gérer utilisateurs])
    CatMat([Gérer catégories et matériels, images, fiches techniques])
    Lire([Consulter les tickets ciblés])
    Accepter([Accepter ou refuser un ticket])
    Resoudre([Résoudre et écrire un compte rendu])
    Historique([Consulter historique])

    Utilisateur --> Auth
    Utilisateur --> Ticket
    Ticket --> Cible
    Utilisateur --> Suivre
    Utilisateur --> Historique
    Admin --> Auth
    Admin --> Ticket
    Admin --> Gerer
    Admin --> CatMat
    Admin --> Suivre
    Tech --> Auth
    Tech --> Lire
    Tech --> Accepter
    Tech --> Resoudre
    Tech --> Historique
    Resoudre --> Historique
```

