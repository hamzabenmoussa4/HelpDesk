# Backlog HelpDesk

Les éléments sont un point de départ pour Jira. Ajuster priorité, estimation, responsable et sprint dans Jira selon le calendrier de l’équipe. Le fichier CSV associé utilise les colonnes `Issue Type, Summary, Description, Priority, Labels, Component`.

| Clé suggérée | Type | Résumé | Priorité | Critères d’acceptation |
| --- | --- | --- | --- | --- |
| KAN-23 | Story | Parcours tickets, matériels et notifications | Haute | Création catégorie/matériel/ticket, ciblage techniciens, acceptation et résolution sont documentés et vérifiables dans la collection Postman. |
| HD-TEST-01 | Story | Couvrir les services backend avec JUnit | Haute | Tests Maven passent avec H2 et génèrent les rapports Surefire. |
| HD-TEST-02 | Story | Vérifier le parcours API Postman | Haute | La collection vérifie santé, session, matériels, création, acceptation, notification, résolution et historique. |
| HD-DOC-01 | Story | Publier guide projet et diagrammes | Moyenne | README, documentation, diagrammes classes et cas d’utilisation sont présents et reliés. |
| HD-OPS-01 | Story | Documenter rapports et journaux | Moyenne | Les commandes de génération des rapports et lecture des logs sont décrites; les secrets sont exclus. |
| HD-SEC-01 | Tech debt | Remplacer les sessions locales de démonstration | Haute | Authentification durable, secrets externes et autorisations côté serveur validées avant usage hors démo. |
| HD-DB-01 | Tech debt | Ajouter des migrations de schéma | Moyenne | Les évolutions du schéma sont versionnées et testées depuis une base vide et une base existante. |
| HD-UI-01 | Bug | Réduire les dépassements budget CSS Angular | Basse | `npm run build` termine sans avertissement de budget CSS. |

Le contenu du CSV est un backlog d’amorçage et ne crée pas automatiquement des tickets Jira. Utiliser l’import CSV Jira puis mapper les colonnes vers le projet et les types disponibles.

