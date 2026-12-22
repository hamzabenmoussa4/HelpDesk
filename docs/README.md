# Documentation HelpDesk

## Règles fonctionnelles

- Un utilisateur ou un administrateur peut ouvrir un ticket. À la création, il choisit une catégorie, puis un matériel de cette catégorie.
- Le demandeur peut adresser le ticket à tous les techniciens ou sélectionner un ou plusieurs techniciens.
- Un technicien ciblé (ou tout technicien si aucune cible explicite) peut accepter ou refuser un ticket ouvert. Le premier technicien qui l’accepte est affecté au ticket.
- L’acceptation enregistre la date de début et passe le ticket à `EN_COURS`. Le technicien affecté peut le résoudre avec un compte rendu; la résolution enregistre la date de fin.
- Les tickets sont visibles dans les parties « pas encore résolus » ou « résolus ». La navigation affiche les notifications qui correspondent aux nouveaux tickets accessibles ou aux tickets acceptés.
- Les administrateurs gèrent les utilisateurs. Les catégories et leurs matériels disposent de formulaires CRUD, d’images et de fiches techniques.

## API principale

Base locale : `http://localhost:8081/api`. Les endpoints métier nécessitant une session reçoivent `Authorization: Bearer <token>`. Les sessions de démonstration sont obtenues via `POST /session`.

| Domaine | Routes principales |
| --- | --- |
| Santé | `GET /health` |
| Session | `POST /session`, `DELETE /session` |
| Catégories | `GET /categories`, `GET /categories/{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `GET /{id}/image` |
| Matériels | `GET /materiels?categorieId={id}`, `POST /materiels`, `PUT /materiels/{id}`, `DELETE /materiels/{id}`, `GET /materiels/{id}/image` |
| Tickets | `GET /tickets`, `POST /tickets`, `GET /tickets/{id}`, `PUT /tickets/{id}`, `DELETE /tickets/{id}` |
| Traitement | `POST /tickets/{id}/accepter`, `/refuser`, `/resoudre` |
| Notifications et techniciens | `GET /tickets/notifications`, `GET /tickets/techniciens` |
| Historique | `GET /tickets/{id}/historique` |
| Utilisateurs | `GET /utilisateurs`, `POST /utilisateurs`, `GET/PUT/DELETE /utilisateurs/{id}` (administrateur) |

Les requêtes de tickets utilisent `titre`, `description`, `priorite`, `categorieId`, `materielId` et `techniciensCiblesIds`. Les requêtes de matériel incluent `nom`, `description`, `ficheTechnique`, `categorieId` et éventuellement `imageDataUrl` (PNG/JPEG/WebP, 2 Mo maximum).

## Données et configuration

Le seed ajoute huit catégories, deux matériels dotés d’une fiche technique par catégorie et six utilisateurs de démonstration. `APP_SEED_ENABLED=false` désactive le seed au démarrage. PostgreSQL est conservé dans le volume Compose `postgres_data`.

Ne commitez jamais `.env`, les mots de passe réels ou les tokens. Les valeurs de `.env.example` et les identifiants documentés ici sont uniquement destinés à l’environnement local de démonstration.

## Tests et journaux

Voir [le plan de tests](tests/plan-de-tests.md) pour les commandes et critères. Les tests unitaires backend utilisent H2 en mémoire et ne nécessitent pas les identifiants PostgreSQL du poste. Maven écrit les logs détaillés dans la console et les résultats Surefire dans `Backend_HelpDesk/target/surefire-reports/`. Pour lire les logs d’exécution Docker :

```powershell
docker compose logs --tail 200 backend
docker compose logs --since 30m backend
```

Les traces peuvent contenir des informations de diagnostic; retirer tokens, mots de passe, courriels personnels et données de ticket avant partage. Les rapports de tests archivés sont sous `docs/rapports/`.

## Diagrammes et planification

- [Classes métier](diagrammes/classes.md)
- [Cas d’utilisation](diagrammes/cas-utilisation.md)
- [Backlog Markdown](backlog/backlog.md) et [CSV pour import Jira](backlog/jira-import.csv)

