# Plan de tests

## Niveaux

| Niveau | Outil | Couverture visée | Rapport |
| --- | --- | --- | --- |
| Unitaire backend | JUnit 5, Mockito, Maven Surefire | validation et images de catégories/matériels, gestion seed, permissions et transitions de tickets | `Backend_HelpDesk/target/surefire-reports/` |
| Démarrage backend isolé | `@SpringBootTest` et H2 mémoire | construction du contexte sans dépendre du PostgreSQL local | Surefire |
| API fonctionnelle | Collection Postman, Newman | connexion, consultation, création de ticket, prise en charge, notification, résolution et historique | `docs/rapports/postman.json`, `docs/rapports/postman.xml` |
| Interface | Angular CLI/Vitest | tests unitaires configurés par Angular | `docs/rapports/angular.xml` et console |
| Compilation UI | Angular CLI | compilation de production | console de build |

## Exécuter le backend

Depuis `Backend_HelpDesk` :

```powershell
.\mvnw.cmd clean test
```

H2 est configuré dans `src/test/resources/application.properties`. Le test ne modifie donc pas la base PostgreSQL de développement. `clean` renouvelle les rapports. Le résumé textuel et XML se trouve ensuite dans `target/surefire-reports/`.

## Exécuter la collection Postman

Lancer l’environnement local :

```powershell
docker compose up -d --build
```

Importer `postman/HelpDesk.postman_collection.json` et `postman/local.postman_environment.json` dans Postman, puis exécuter la collection. En ligne de commande, Newman joue les mêmes assertions :

```powershell
npx --yes newman run postman/HelpDesk.postman_collection.json `
  -e postman/local.postman_environment.json `
  --reporters cli,junit `
  --reporter-junit-export docs/rapports/postman.xml
```

Ou lancer la suite complète et archiver automatiquement les logs : `./scripts/run-quality.ps1`.

La collection se sert de variables en mémoire pour les tokens et IDs créés. Le rapport d’exécution ne doit contenir ni token ni mot de passe. Elle crée un ticket de démonstration et le laisse résolu pour consultation dans l’interface. Réinitialiser les données de démo en recréant la base uniquement si cette opération est voulue; elle supprime toutes les données PostgreSQL locales.

## Scénarios et critères

1. `GET /health` renvoie HTTP 200 et `status=UP`.
2. L’utilisateur de démonstration reçoit un token et le rôle `UTILISATEUR`.
3. Les catégories actives retournent au moins une catégorie; chaque matériel listé référence cette catégorie et expose sa fiche technique. La collection vérifie aussi création, modification et suppression d’un matériel temporaire.
4. L’utilisateur peut lire la liste des techniciens et créer un ticket valide lié à un matériel et ciblé vers les techniciens choisis.
5. Un technicien voit le ticket ouvert, l’accepte et reçoit `EN_COURS` avec `dateDebut` renseignée.
6. L’utilisateur reçoit une notification pendant le traitement.
7. Le technicien résout le ticket avec un compte rendu; `dateResolution` est présente.
8. L’utilisateur peut relire les détails et l’événement de résolution dans l’historique.

## Journalisation

Conserver les journaux de tests avec la date, le commit testé, la commande, le code de sortie et les rapports. Ne pas archiver de sortie de terminal contenant secrets ou données personnelles. Pour un incident local, `docker compose logs --since 30m backend` fournit les traces backend de la période.

