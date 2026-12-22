# HelpDesk

Application de support interne : les utilisateurs et administrateurs déclarent des tickets, les techniciens les prennent en charge, puis enregistrent leur résolution.

## Démarrage local

Prérequis : Docker Desktop (avec Compose), Java 21 et Node.js 22 pour les développements locaux. Copier `.env.example` vers `.env`, puis garder les valeurs de démonstration locales. Les comptes de démonstration sont réservés aux essais.

```powershell
Copy-Item .env.example .env
docker compose up -d --build
```

Ouvrir l’interface sur <http://localhost:4200>. L’API répond sur <http://localhost:8081/api/health>.

| Rôle | E-mail | Mot de passe |
| --- | --- | --- |
| Utilisateur | `demandeur@helpdesk.local` | `Demandeur123!` |
| Technicien | `technicien@helpdesk.local` | `Technicien123!` |
| Administrateur | `admin@helpdesk.local` | `Admin123!` |

Les sessions sont locales et gardées en mémoire par le backend. Les utilisateurs additionnels seedés sont des fiches de démonstration; seuls les trois comptes ci-dessus ouvrent une session.

## Architecture

- `Backend_HelpDesk/` : API Spring Boot 4, Java 21, Spring Data JPA, validation et PostgreSQL.
- `Frontend_HelpDesk/` : interface Angular 21.
- `postman/` : collection Postman importable et environnement local d’exemple.
- `docs/` : documentation, diagrammes Mermaid, backlog Jira et résultats de vérification.
- `compose.yaml` : PostgreSQL, API et interface.

Le modèle relie une catégorie à ses matériels, et un ticket à un matériel, un demandeur, un technicien assigné et des techniciens cibles. Le détail du cycle métier est dans [la documentation fonctionnelle](docs/README.md).

## Vérifications

```powershell
./scripts/run-quality.ps1
```

Le script exécute Maven/JUnit, la collection Postman via Newman, Vitest et le build Angular. Il sauvegarde les journaux et un résumé sous `docs/rapports/`. Maven produit aussi les rapports Surefire sous `Backend_HelpDesk/target/surefire-reports/`.

## Documentation

- [Guide d’installation et documentation](docs/README.md)
- [Plan de tests et procédures](docs/tests/plan-de-tests.md)
- [Backlog prêt à importer dans Jira](docs/backlog/)
- [Diagramme de classes](docs/diagrammes/classes.md)
- [Diagramme de cas d’utilisation](docs/diagrammes/cas-utilisation.md)
- [Données de démonstration](docs/donnees-de-test.md)

