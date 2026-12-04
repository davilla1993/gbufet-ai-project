# SYGEFE — Procédure de déploiement en production

Destinataires : équipe d'exploitation. Aucune connaissance de l'application n'est nécessaire,
seulement Docker et `docker compose` sur le serveur d'applications (Linux).

---

## 1. Architecture

```
Postes des agents ──HTTPS──▶ proxy central DGTCP ──HTTP──▶ serveur d'applications
                             appli.tresorpublic.gouv.tg      ┌──────────────────────────────────┐
                             /sygefe/... (chemin complet)    │ sygefe-nginx   (port HTTP_PORT)   │
                                                             │      │                             │
                                                             │      ▼                             │
                                                             │ sygefe-app     (non publié)        │──▶ serveur PostgreSQL
                                                             │      ▲                             │
                                                             │ sygefe-admin   (port SBA_PORT)     │
                                                             └──────────────────────────────────┘
```

| Conteneur | Rôle | Exposé |
|---|---|---|
| `sygefe-nginx` | Point d'entrée appelé par le proxy central | `HTTP_PORT` (80 par défaut) |
| `sygefe-app` | Application (écran + API) | Non : seulement sur le réseau Docker interne |
| `sygefe-admin` | Supervision technique (Spring Boot Admin) | `SBA_PORT` (8090), **réseau interne seulement** |

- Adresse publique : `https://appli.tresorpublic.gouv.tg/sygefe/`
- Le HTTPS et le certificat sont gérés par le **proxy central**, qui transmet le chemin complet
  (`/sygefe/...`) au port `HTTP_PORT` du serveur d'applications.
- La base de données PostgreSQL est sur son propre serveur (hors Docker). Sa sauvegarde relève
  de l'équipe en charge de ce serveur.

## 2. Prérequis

**Serveur d'applications**
- Linux, Docker Engine 24 ou plus récent, `docker compose` (plugin v2).
- Flux sortant vers le serveur PostgreSQL (port 5432) et vers le serveur de messagerie (SMTP).
- Flux entrant sur `HTTP_PORT` depuis le **proxy central uniquement** (pare-feu).
- Flux entrant sur `SBA_PORT` depuis les postes des administrateurs uniquement (pare-feu).

**Proxy central**
- Règle : `https://appli.tresorpublic.gouv.tg/sygefe/` → `http://<serveur-applications>:<HTTP_PORT>/sygefe/`
  (chemin complet conservé, sans réécriture).
- En-têtes à transmettre : `X-Forwarded-For` et `X-Forwarded-Proto: https`.
- Indiquer à l'équipe projet l'**adresse IP du proxy central** (valeur de `TRUSTED_PROXIES`).

**Base de données**
- PostgreSQL 14 ou plus récent, extension `pgcrypto` disponible.
- Compte applicatif dédié, **propriétaire de la base** : `CREATE DATABASE sygefe_db OWNER <compte>;`.
  L'application crée elle-même ses tables au premier démarrage et les complète à chaque mise à jour ;
  depuis PostgreSQL 15, un compte qui n'est pas propriétaire ne peut pas créer de tables dans `public`.
- Base laissée **vide** : les scripts d'initialisation s'exécutent après le premier démarrage (§ 4).
- Compte auditeur : l'application ne permet pas à l'administrateur de le modifier. Mot de passe oublié,
  déverrouillage, changement de titulaire : `docs/scripts/auditeur.sql` (mode d'emploi en tête du fichier).

## 3. Livraison reçue

L'équipe projet dépose dans le répertoire des images un dossier `<version>/` contenant :

| Fichier | Contenu |
|---|---|
| `sygefe-app-<version>.tar` | Image de l'application |
| `sygefe-nginx-<version>.tar` | Image nginx |
| `sygefe-admin-<version>.tar` | Image Spring Boot Admin |
| `docker-compose.yml` | Description des trois conteneurs |
| `.env.example` | Modèle de configuration |
| `SHA256SUMS` | Empreintes de contrôle |

## 4. Première installation

```bash
# 1. Dossier de l'application
sudo mkdir -p /opt/sygefe && cd /opt/sygefe
# Dossier des logs, accessible en écriture à l'utilisateur de l'application (UID 10001)
mkdir -p logs && chown 10001:10001 logs

# 2. Copier la livraison, puis vérifier son intégrité (toutes les lignes doivent finir par « OK »)
cp /<répertoire-images>/<version>/* /<répertoire-images>/<version>/.env.example .
sha256sum -c SHA256SUMS

# 3. Charger les images
for f in sygefe-*-<version>.tar; do docker load -i "$f"; done

# 4. Configuration : renseigner chaque valeur (voir les commentaires du fichier)
cp .env.example .env
chmod 600 .env
vi .env          # SYGEFE_VERSION=<version>, base, secrets, SMTP, TRUSTED_PROXIES…

# 5. Démarrer : l'application crée les tables dans la base vide
docker compose up -d

# 6. Attendre que sygefe-app soit « healthy » (jusqu'à 90 s)
docker compose ps
```

**7. Initialiser la base** (première installation uniquement, une fois `sygefe-app` en `healthy`) :
faire exécuter par l'équipe en charge de PostgreSQL les deux scripts fournis par l'équipe projet,
dans cet ordre :

```bash
psql -v ON_ERROR_STOP=1 -U postgres -d sygefe_db -f init.sql
psql -v ON_ERROR_STOP=1 -U postgres -d sygefe_db -f nomenclature_etat.sql
```

`init.sql` crée les référentiels, le compte administrateur `admin` et le compte auditeur `auditor`
(mots de passe provisoires indiqués en tête du script, à changer à la première connexion).
Il échoue si les tables n'existent pas encore : d'où son exécution après le premier démarrage.

**8. Contrôler** : voir § 6.

Générer les secrets (`JWT_SECRET`, mots de passe) avec : `openssl rand -base64 64`.

## 5. Mise à jour vers une nouvelle version

```bash
cd /opt/sygefe
cp /<répertoire-images>/<nouvelle-version>/*.tar /<répertoire-images>/<nouvelle-version>/SHA256SUMS .
sha256sum -c SHA256SUMS --ignore-missing
for f in sygefe-*-<nouvelle-version>.tar; do docker load -i "$f"; done

# Si la livraison contient un docker-compose.yml modifié, le remplacer.
# Comparer aussi .env.example avec .env : ajouter les nouvelles variables éventuelles.

# Avant tout redémarrage : faire réaliser une sauvegarde de la base (le démarrage peut ajouter
# des colonnes ou des tables).
vi .env          # SYGEFE_VERSION=<nouvelle-version>
docker compose up -d
docker compose ps
```

**Retour arrière** : remettre l'ancienne valeur de `SYGEFE_VERSION` dans `.env`, puis
`docker compose up -d` (les images précédentes restent chargées tant qu'elles ne sont pas supprimées).

## 6. Contrôles après démarrage

| Contrôle | Commande / action | Résultat attendu |
|---|---|---|
| Conteneurs | `docker compose ps` | Trois conteneurs `running`, `sygefe-app` en `healthy` (jusqu'à 90 s) |
| Point d'entrée local | `curl -sI http://localhost:<HTTP_PORT>/sygefe/` | `HTTP/1.1 200` |
| Adresse publique | `https://appli.tresorpublic.gouv.tg/sygefe/` | Page de connexion de SYGEFE |
| Supervision | `http://<serveur-applications>:<SBA_PORT>/` | Tableau de bord Spring Boot Admin, application `UP` |

## 7. Exploitation courante

| Besoin | Commande |
|---|---|
| Journaux en direct | `docker compose logs -f sygefe-app` |
| Fichier de logs de l'application | `/opt/sygefe/logs/gbufet-backend.log` (un fichier par jour, compressé, conservé 90 jours, 2 Go au plus) |
| Pièces justificatives (volume `sygefe-pieces`) | Emplacement : `docker volume inspect sygefe-pieces`. À sauvegarder avec la base : la base décrit les pièces, le volume contient les fichiers. Sauvegarde : `docker run --rm -v sygefe-pieces:/pieces:ro -v "$PWD":/sauvegarde alpine tar czf /sauvegarde/pieces-$(date +%F).tar.gz -C /pieces .` |
| Retrouver une erreur signalée par un agent | `zgrep <référence> /opt/sygefe/logs/gbufet-backend.log*` (lit aussi les anciens fichiers compressés) puis `docker compose logs sygefe-nginx \| grep <référence>` |
| Redémarrer l'application | `docker compose restart sygefe-app` |
| Arrêter / démarrer tout | `docker compose down` / `docker compose up -d` |
| Images chargées | `docker image ls 'sygefe-*'` |
| Libérer l'espace des anciennes versions | `docker image rm sygefe-app:<ancienne> sygefe-nginx:<ancienne> sygefe-admin:<ancienne>` |

### Référence d'erreur

Chaque requête reçoit une référence (32 caractères), créée par nginx. Elle figure dans chaque ligne
de log de l'application (`[0123…]`), dans le journal d'accès de nginx (`rid=0123…`) et dans le message
« Erreur serveur inattendue (référence : …) » affiché à l'agent. Demander cette référence à l'agent
suffit pour retrouver toutes les lignes de la requête.

Les journaux des conteneurs (`docker compose logs`) sont limités à 5 fichiers de 20 Mo par conteneur.

## 8. Incidents fréquents

| Symptôme | Cause probable |
|---|---|
| `sygefe-app` redémarre en boucle | Variable obligatoire absente ou base injoignable : `docker compose logs sygefe-app`. Une fois la cause corrigée, relancer `docker compose up -d` : `sygefe-nginx`, qui attend une application `healthy`, ne démarre pas seul |
| Page blanche ou erreurs 404 sur les fichiers | Le proxy central réécrit le chemin : il doit transmettre `/sygefe/...` tel quel |
| Connexion acceptée puis déconnexion immédiate | Le site n'est pas servi en HTTPS de bout en bout côté navigateur (cookie `Secure`) |
| Toutes les actions tracées avec la même adresse IP | `TRUSTED_PROXIES` ne contient pas l'adresse du proxy central |
| Emails (codes OTP, mots de passe) non reçus | Paramètres `MAIL_*` ; `docker compose logs sygefe-app` |
