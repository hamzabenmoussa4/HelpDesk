# Orchestration Kubernetes (Minikube) et Supervision Grafana — HelpDesk

Ce dossier regroupe les manifestes Kubernetes locaux (**KAN-24**) ainsi que la pile légère de supervision **Prometheus + Grafana** (**KAN-25**) pour le backend Spring Boot 4 / Java 21 (`Backend_HelpDesk/`) et sa base PostgreSQL 16.

Toutes les commandes ci-dessous sont prévues pour **Windows PowerShell** et s’exécutent depuis la racine du dépôt `HelpDesk/`.

---

## Structure des manifestes

```text
kubernetes/
├── namespace.yaml              # Namespace dédié : helpdesk
├── configmap.yaml              # Variables non sensibles (SERVER_PORT=8080, SPRING_DATASOURCE_URL...)
├── secret.yaml                 # Identifiants PostgreSQL encodés en Base64 (démo locale)
├── postgres-service.yaml       # Service headless (port 5432) pour le StatefulSet PostgreSQL
├── postgres-statefulset.yaml   # StatefulSet postgres:16-alpine + PVC persistant de 1Gi
├── deployment.yaml             # Deployment helpdesk-backend (RollingUpdate + probes /api/health)
├── service.yaml                # Service NodePort (port 8080 / nodePort 30080)
└── monitoring/
    ├── prometheus-configmap.yaml   # Configuration scrape Prometheus (auto, apiserver, cAdvisor, pods)
    ├── prometheus-deployment.yaml  # RBAC lecture seule + Deployment & Service Prometheus (9090)
    └── grafana-deployment.yaml     # Datasource Prometheus + Dashboard HelpDesk pré-provisionnés (3000)
```

> **Note de sécurité (`secret.yaml`)** : les `Secret` Kubernetes sont uniquement encodés en **Base64** et ne sont **pas chiffrés au repos par défaut** dans `etcd`. Les valeurs fournies ici (`helpdesk_app` / `change_me_k8s_local`) servent exclusivement aux essais locaux sur Minikube.

---

## 1. Prérequis et démarrage de Minikube

Prérequis sur le poste Windows :
- **Docker Desktop** démarré (moteur Linux containers actif)
- **Minikube** (`winget install -e --id Kubernetes.minikube`)
- **kubectl** (`winget install -e --id Kubernetes.kubectl`)

Ouvrir PowerShell à la racine du projet `HelpDesk/` et démarrer le cluster :

```powershell
# Vérifier les versions installées
docker --version
minikube version
kubectl version --client

# Démarrer le cluster local Minikube avec le driver Docker
minikube start --driver=docker

# Vérifier l'état du cluster et du contexte kubectl
minikube status
kubectl cluster-info
```

---

## 2. Construire l’image `helpdesk-backend:local` dans Minikube

Le manifeste `kubernetes/deployment.yaml` utilise `image: helpdesk-backend:local` avec `imagePullPolicy: IfNotPresent`. Il faut donc construire l’image localement avec Docker puis la charger dans Minikube :

```powershell
# Construire l'image Docker localement puis la charger dans Minikube
docker build -t helpdesk-backend:local -f Backend_HelpDesk/Dockerfile Backend_HelpDesk
minikube image load helpdesk-backend:local

# Vérifier que l'image est bien présente dans Minikube
minikube image ls | Select-String "helpdesk-backend"
```

---

## 3. Déployer les manifestes Kubernetes et le monitoring

> **Astuce** : `kubectl apply -f kubernetes/` parcourt les fichiers par ordre alphabétique (`configmap.yaml` avant `namespace.yaml`). Appliquer d’abord `kubernetes/namespace.yaml` garantit que le namespace `helpdesk` existe dès la première commande.

```powershell
# 1. Créer le namespace helpdesk
kubectl apply -f kubernetes/namespace.yaml

# 2. Appliquer la base PostgreSQL, ConfigMap, Secret, Deployment et Service backend
kubectl apply -f kubernetes/

# 3. Appliquer la pile de supervision Prometheus + Grafana (KAN-25)
kubectl apply -f kubernetes/monitoring/
```

---

## 4. Vérifier les Pods, Services, Deployments, StatefulSet et PVC

```powershell
# Attendre que PostgreSQL puis le backend passent à l'état Ready
kubectl rollout status statefulset/postgres -n helpdesk --timeout=120s
kubectl rollout status deployment/helpdesk-backend -n helpdesk --timeout=180s

# Vue d'ensemble complète du namespace helpdesk
kubectl get pods,svc,deploy,statefulset,pvc -n helpdesk
```

Tester l’endpoint de santé `/api/health` du backend exposé sur le port `8080` :

```powershell
# Dans un terminal dédié (laisser actif pendant le test) :
kubectl port-forward svc/helpdesk-backend-service 8080:8080 -n helpdesk
```

Dans un second terminal PowerShell :

```powershell
Invoke-RestMethod http://localhost:8080/api/health
```

Réponse attendue :

```text
status application
------ -----------
UP     HelpDesk
```

---

## 5. Tester la persistance des données PostgreSQL (StatefulSet + PVC)

Ce test prouve que le volume `PersistentVolumeClaim` (`postgres-storage-postgres-0`, `1Gi`) conserve les données même en cas de suppression ou de crash du Pod `postgres-0`.

```powershell
# 1. Créer une table témoin et insérer un enregistrement dans postgres-0
kubectl exec -n helpdesk postgres-0 -- psql -U helpdesk_app -d helpdesk_dev -c "CREATE TABLE IF NOT EXISTS k8s_persistence_check (id SERIAL PRIMARY KEY, note TEXT, created_at TIMESTAMPTZ DEFAULT NOW()); INSERT INTO k8s_persistence_check (note) VALUES ('Persistance PVC validee sur Minikube'); SELECT * FROM k8s_persistence_check;"

# 2. Supprimer volontairement le Pod PostgreSQL
kubectl delete pod postgres-0 -n helpdesk

# 3. Attendre que le StatefulSet recrée automatiquement postgres-0 et qu'il soit Ready
kubectl wait --for=condition=Ready pod/postgres-0 -n helpdesk --timeout=120s

# 4. Vérifier que l'enregistrement créé avant suppression est toujours présent
kubectl exec -n helpdesk postgres-0 -- psql -U helpdesk_app -d helpdesk_dev -c "SELECT * FROM k8s_persistence_check;"
```

---

## 6. Mise à l’échelle (`kubectl scale`) et mise à jour sans interruption (Rolling Update)

### Mise à l’échelle horizontale (Scaling)

```powershell
# Passer le backend à 3 réplicas
kubectl scale deployment helpdesk-backend --replicas=3 -n helpdesk

# Observer la montée en charge des Pods
kubectl rollout status deployment/helpdesk-backend -n helpdesk
kubectl get pods -l app=helpdesk-backend -n helpdesk

# Revenir à 2 réplicas si souhaité
kubectl scale deployment helpdesk-backend --replicas=2 -n helpdesk
```

> **Note architecture** : les sessions de démonstration étant conservées en mémoire par instance backend (voir le `README.md` principal), la montée en charge horizontale valide l’équilibrage des routes sans état (`/api/health`, etc.) et la haute disponibilité du déploiement.

### Rolling Update (`maxUnavailable: 0`, `maxSurge: 1`)

Grâce aux sondes `startupProbe` et `readinessProbe` sur `/api/health`, Kubernetes attend que chaque nouveau Pod soit `Ready` avant d’arrêter l’ancien :

```powershell
# 1. Construire une nouvelle version taguée de l'image puis la charger dans Minikube
docker build -t helpdesk-backend:v2 -f Backend_HelpDesk/Dockerfile Backend_HelpDesk
minikube image load helpdesk-backend:v2

# 2. Déclencher le Rolling Update vers la nouvelle image
kubectl set image deployment/helpdesk-backend helpdesk-backend=helpdesk-backend:v2 -n helpdesk

# 3. Suivre le déploiement progressif jusqu'à achèvement
kubectl rollout status deployment/helpdesk-backend -n helpdesk
kubectl rollout history deployment/helpdesk-backend -n helpdesk

# (Optionnel) Revenir à la révision précédente (Rollback)
kubectl rollout undo deployment/helpdesk-backend -n helpdesk
kubectl rollout status deployment/helpdesk-backend -n helpdesk
```

---

## 7. Ouvrir Grafana et Prometheus (KAN-25)

Vérifier que les Pods de supervision sont prêts :

```powershell
kubectl rollout status deployment/prometheus -n helpdesk --timeout=120s
kubectl rollout status deployment/grafana -n helpdesk --timeout=120s
```

### Accès à Prometheus (`http://localhost:9090`)

```powershell
kubectl port-forward svc/prometheus-service 9090:9090 -n helpdesk
```

- Ouvrir <http://localhost:9090/targets> dans le navigateur pour vérifier les cibles supervisées (`prometheus`, `kubernetes-apiserver`, `kubernetes-nodes-cadvisor`, `kubernetes-pods`).
- Exemple de requête PromQL : `container_memory_working_set_bytes{namespace="helpdesk", pod!=""}`

### Accès à Grafana (`http://localhost:3000`)

Dans un autre terminal PowerShell :

```powershell
kubectl port-forward svc/grafana-service 3000:3000 -n helpdesk
```

- Ouvrir <http://localhost:3000>
- **Identifiants par défaut** :
  - Utilisateur : `admin`
  - Mot de passe : `admin`
- La source de données **Prometheus** (`http://prometheus-service:9090`) est **pré-configurée par défaut** via ConfigMap.
- Ouvrir **Dashboards** → **HelpDesk - Supervision Kubernetes (Minikube)** pour visualiser immédiatement :
  - le nombre de cibles Prometheus actives (`UP`),
  - le nombre de Pods actifs dans le namespace `helpdesk`,
  - la consommation **Mémoire (Mo)** et **CPU (cœurs)** en temps réel de chaque Pod (`helpdesk-backend`, `postgres-0`, `prometheus`, `grafana`).

---

## 8. Nettoyage de l’environnement

```powershell
# Supprimer toutes les ressources du namespace helpdesk (ainsi que le ClusterRole Prometheus)
kubectl delete -f kubernetes/monitoring/
kubectl delete -f kubernetes/

# Arrêter Minikube sans supprimer la VM/conteneur
minikube stop
```
