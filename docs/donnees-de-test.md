# Données de test

Au démarrage du backend, le seed ajoute huit catégories illustrées, deux matériels par catégorie et six utilisateurs fictifs. Les catégories, matériels et comptes portant déjà le même nom ou la même adresse sont conservés. Une catégorie ou un matériel du seed sans image reçoit son illustration.

Pour désactiver le seed, définir `APP_SEED_ENABLED=false` dans le fichier `.env` ou dans l’environnement du backend. Les données déjà créées restent en base.

Dans **Catégories**, choisir une image PNG, JPEG ou WebP de 2 Mo maximum lors de la création ou de la modification. Ouvrir **Matériels** sur une catégorie pour créer, consulter, modifier ou supprimer ses matériels, leurs fiches techniques et leurs images. Sans image, l’élément affiche une illustration par défaut.

Les trois comptes de démonstration de la page de connexion sont validés par le backend. Les autres utilisateurs du seed sont des fiches métier pour tester la liste et les tickets. Ils ne disposent pas d’identifiants de connexion supplémentaires.

Le rôle utilisateur est exposé sous le nom `UTILISATEUR`. La valeur historique `DEMANDEUR` reste compatible avec les données PostgreSQL existantes.

Un utilisateur ou un administrateur crée un ticket ouvert en choisissant d’abord la catégorie, puis un matériel de cette catégorie. Il peut adresser le ticket à tous les techniciens (option par défaut) ou cocher un ou plusieurs techniciens. Un technicien peut l’accepter ou le refuser. L’acceptation le passe en cours, l’affecte au technicien et enregistre le début du traitement. Le technicien affecté peut ensuite le résoudre et joindre un compte rendu à l’historique, ce qui enregistre la date de fin. Un refus laisse le ticket disponible aux autres techniciens ciblés.

La navigation **Tickets & alertes** affiche un compteur rouge : nouveaux tickets accessibles au technicien, ou tickets de l’utilisateur acceptés et en cours. La page des tickets sépare les tickets **À traiter** des tickets **Résolus**. Ouvrir **Détails** pour voir description, dates, catégorie, matériel, affectation et historique.

Les sessions de démonstration sont conservées en mémoire et expirent au redémarrage du backend. Les identifiants de démonstration sont publics et réservés aux essais locaux.

Pour reconstruire les services locaux en conservant PostgreSQL, lancer `docker compose up -d --build backend frontend`.
