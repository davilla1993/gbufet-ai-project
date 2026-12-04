# SYGEFE AI — Assistant IA pour la gestion budgétaire publique

Projet du **mémoire de Master 2 IA & Big Data** : un assistant conversationnel fiable, fondé sur la génération augmentée par recherche (RAG) et l'appel d'outils, ajouté à SYGEFE.

L'assistant répond en français, depuis l'application, à cinq besoins : support utilisateur, législation financière (lois, décrets, directives UEMOA), rapports prévus, rapports non prévus et projections budgétaires. Le modèle tourne en local et ne produit jamais un chiffre lui-même : les montants viennent d'outils qui interrogent les données, dans les limites des droits de l'utilisateur connecté.

- **Module IA** : [`gbufet-ai/`](gbufet-ai/README.md) — commencer par la [note de cadrage](gbufet-ai/docs/NOTE_DE_CADRAGE.md).
- **Données** : fictives uniquement ; aucune donnée réelle de la DGTCP.
- **Soutenance visée** : septembre-octobre 2027.

Ce dépôt part d'une copie de SYGEFE 1.0.0, l'application livrée à la DGTCP, décrite ci-dessous.

---

## Application support : GBUFET — Gestion du Budget du Fonds d'Equipement du Trésor

> Nom affiché dans l'application : **SYGEFE**.

Application de gestion budgétaire institutionnelle développée pour la **Direction Générale du Trésor et de la Comptabilité Publique (DGTCP)**.

---

## Table des matières

1. [Présentation](#présentation)
2. [Stack technique](#stack-technique)
3. [Architecture du projet](#architecture-du-projet)
4. [Prérequis](#prérequis)
5. [Installation et démarrage](#installation-et-démarrage)
6. [Variables d'environnement](#variables-denvironnement)
7. [Comptes par défaut](#comptes-par-défaut)
8. [Rôles et permissions](#rôles-et-permissions)
9. [Modules fonctionnels](#modules-fonctionnels)
10. [Circuits métier](#circuits-métier)

---

## Présentation

GBUFET couvre l'ensemble du cycle budgétaire du Fonds d'Equipement du Trésor :

- **Élaboration** : saisie des prévisions budgétaires par direction, circuit de validation multi-niveaux
- **Exécution** : liquidation des dépenses, suivi trimestriel, taux d'exécution
- **Compte de Réserve** : gestion des opérations crédit/débit du compte fonds de réserve
- **Administration** : gestion des utilisateurs, rôles, permissions, directions, postes

---

## Stack technique

| Couche | Technologie |
|--------|-------------|
| Frontend | Angular 21 — Standalone Components, Signals |
| Backend | Spring Boot 4.2.0 — Java 21 |
| Sécurité | Spring Security 6.3+ — JWT stateless |
| Base de données | PostgreSQL (pgcrypto pour BCrypt) |
| ORM | Spring Data JPA / Hibernate |
| Build frontend | Vite (via Angular CLI 21) |
| Build backend | Maven |

---

## Architecture du projet

```
gbufet-ai-project/
├── gbufet-ai/           # Module IA du mémoire (docs, puis service FastAPI)
├── gbufet-app/          # Frontend Angular
│   └── src/app/
│       ├── components/layout/   # Sidebar, Header
│       ├── core/
│       │   ├── models/          # DTOs TypeScript
│       │   ├── services/        # Services HTTP + AuthService
│       │   └── guards/          # authGuard, authInterceptor
│       └── pages/
│           ├── login/
│           ├── dashboard/
│           ├── budget/          # Élaboration, Visa, Validation
│           ├── execution/       # Liquidation, Suivi, Taux
│           ├── compte/          # Relevé, Historique
│           ├── supervision/     # Journal d'audit
│           └── admin/           # Utilisateurs, Rôles, Directions, Nomenclature
│
└── gbufet-backend/      # Backend Spring Boot
    └── src/main/java/com/dgtcp/gbufet_backend/
        ├── model/               # Entités JPA
        ├── enums/               # RoleName, statuts workflow
        ├── dto/                 # DTOs d'échange API
        ├── repository/          # Repositories Spring Data
        ├── service/             # Logique métier
        ├── controller/          # Endpoints REST
        ├── security/            # JWT, SecurityConfig, Filters
        └── resources/
            ├── application.yml       # Configuration commune (sans secrets)
            ├── application-dev.yml   # Profil dev (valeurs publiques)
            └── application-prod.yml  # Profil prod
```

---

## Prérequis

- **Java 21+**
- **Maven 3.9+**
- **Node.js 20+** et **npm**
- **PostgreSQL 14+** avec l'extension `pgcrypto`
- Angular CLI : `npm install -g @angular/cli`

---

## Installation et démarrage

### 1. Base de données

```sql
CREATE DATABASE sygefe_db;
```

Puis suivre la procédure en tête de **`docs/scripts/init.sql`** :

1. Démarrer le backend une fois : Hibernate crée les tables. L'application ne crée **aucune donnée** au démarrage.
2. Exécuter `docs/scripts/init.sql` (pgAdmin ou psql) : permissions, directions, postes, rôles et leurs permissions, statuts des circuits, configuration, compte `admin`.
3. Charger la nomenclature : `docs/scripts/nomenclature_etat.sql`.
4. Se connecter en `admin`, changer le mot de passe provisoire, créer les comptes puis l'exercice depuis l'interface.

### 2. Backend

```bash
cd gbufet-backend

# Développement : profil dev, actif par défaut (application-dev.yml)
mvn spring-boot:run
```

Le backend démarre sur **http://localhost:8082**.
`application.yml` ne fait qu'activer le profil `dev` ; toute la configuration est dans `application-dev.yml` et `application-prod.yml` (backend comme `gbufet-admin-server`).
**En production, `SPRING_PROFILES_ACTIVE=prod` est indispensable** : sans elle, le serveur tourne avec les valeurs publiques du dev.

### 3. Frontend

```bash
cd gbufet-app
npm install
ng serve
```

L'application est accessible sur **http://localhost:4200**.

---

## Variables d'environnement

| Variable | Description | Valeur par défaut (dev) |
|----------|-------------|------------------------|
| `SPRING_PROFILES_ACTIVE` | `dev` ou `prod` — **obligatoire en production** | `dev` |
| `JWT_SECRET` | Clé secrète HMAC-SHA256 (≥ 64 caractères, vérifié au démarrage) | Valeur de dev dans `application-dev.yml` |
| `JWT_EXPIRATION` | Durée de validité du token (ms) ; ensuite, reconnexion | `21600000` (6 h) |
| `DATABASE_URL` | URL JDBC PostgreSQL | `jdbc:postgresql://localhost:5432/sygefe_db` |
| `DATABASE_USERNAME` | Utilisateur PostgreSQL | `postgres` |
| `DATABASE_PASSWORD` | Mot de passe PostgreSQL | `toor` |
| `CORS_ALLOWED_ORIGINS` | Origine autorisée pour le CORS | `http://localhost:4200` |
| `COOKIE_SECURE` | Cookie du JWT réservé à HTTPS | `false` en dev, `true` en prod |
| `APP_URL` | Adresse de l'application, donnée dans l'email du mot de passe provisoire | `http://localhost:4200` |
| `TRUSTED_PROXIES` | Reverse-proxy dont l'en-tête `X-Forwarded-For` est cru (IP d'audit, limiteur de connexion), liste CIDR | `127.0.0.1/32, ::1/128` (proxy sur la même machine) |
| `HIBERNATE_DDL_AUTO` | Mode DDL Hibernate | `update` |
| `LOG_FILE_PATH` | Chemin du fichier de logs (lu par Actuator `/actuator/logfile` → Spring Boot Admin) | `logs/gbufet-backend.log` (relatif) |
| `ACTUATOR_USERNAME` / `ACTUATOR_PASSWORD` | Identifiants HTTP Basic sur `/actuator/**` | `sba-client` / à définir |
| `SBA_SERVER_URL` | URL du serveur Spring Boot Admin | `http://localhost:8090` |
| `SBA_ADMIN_USER` / `SBA_ADMIN_PASSWORD` | Identifiants pour l'enregistrement auprès de Spring Boot Admin | `admin` / à définir |
| `SBA_CLIENT_SERVICE_URL` | URL par laquelle Spring Boot Admin doit joindre cette instance | `http://localhost:8082` |

> **Production** : déploiement Docker (trois conteneurs : application, nginx, Spring Boot Admin) sous `https://appli.tresorpublic.gouv.tg/sygefe/`. Construction des images : `deploy/build-images.sh <version>` ; procédure pour l'exploitation : **`docs/DEPLOIEMENT.md`** ; configuration commentée : **`deploy/.env.example`**. Avec `SPRING_PROFILES_ACTIVE=prod`, aucun secret n'a de valeur par défaut : `JWT_SECRET`, `DATABASE_*`, `ACTUATOR_PASSWORD` et `SBA_ADMIN_PASSWORD` doivent être définis, sinon le serveur refuse de démarrer. Ne jamais reprendre les valeurs de `application-dev.yml` (publiques).

---

## Comptes par défaut

> Mots de passe publics, hashés en BCrypt (`pgcrypto`) par les scripts : chaque compte est créé avec `first_login = true` et doit changer son mot de passe à la première connexion.

| Username | Mot de passe | Rôle | Script |
|----------|-------------|------|--------|
| `admin` | voir `docs/scripts/init.sql` | ADMIN | `init.sql` (créé aussi en production) |
| `auditor` | voir `docs/scripts/init.sql` | AUDITOR | `init.sql` (créé aussi en production ; géré ensuite par `docs/scripts/auditeur.sql`) |

---

## Rôles et permissions

### Rôles métier

| Rôle | Description | Accès |
|------|-------------|-------|
| `AFM` | Agent Finances et Matériel | Saisie des prévisions (la création des liquidations est réservée au CDFM) |
| `CDFM` | Chef Division Finances et Matériel | Saisie + soumission au visa (D1→D2, C1→C2) |
| `OD` | Ordonnateur Délégué | Validation visa budget (D2→D3A/D3B) et liquidations (C2→C3A/C3B) |
| `OP` | Ordonnateur Principal | Adoption budget (D3A→D4A) et approbation liquidations (C3A→C4A) |
| `TGE` | Trésorier Général de l'État | Vision lecture seule budget adopté, gestion compte de réserve |
| `ACF` | Agent Consignation des Fonds | Consultation et saisie des opérations du compte de réserve |
| `CDCF` | Chef Division Consignation des Fonds | Opérations du compte de réserve |

### Rôles système

| Rôle | Description |
|------|-------------|
| `ADMIN` | Administrateur système — gestion utilisateurs, rôles, directions, postes uniquement |
| `AUDITOR` | Auditeur — lecture seule : journal d'audit uniquement (menu Supervision) |

### Permissions (21 au total)

Les permissions suivent la convention `entité:action` :

`user:read/write` · `role:read/write` · `direction:read/write` · `poste:read/write` · `exercice:read/write` · `nomenclature:read/write` · `ligne:read/write` · `liquidation:read/write` · `compte:read/write` · `prestataire:read/write` · `audit:read`

La navigation (sidebar) est filtrée automatiquement selon les permissions du token JWT.

---

## Modules fonctionnels

### Paramétrage
- **Exercices Budgétaires** : un seul exercice ouvert à la fois (`forceCloseOthers`)
- **Nomenclature Budgétaire** : arbre 3 niveaux (Chapitre → Article → Paragraphe), versionnement BROUILLON/ACTIVE/ARCHIVEE, protection si déjà utilisée dans une ligne
- **Prestataires** : deux types — ENTREPRISE (IFU/RCCM) et INDIVIDUEL (CNI/Passeport), normalisation automatique des noms
- **Directions & Postes** : référentiels organisationnels

### Administration
- **Gestion des Utilisateurs** : CRUD, activation/désactivation, mot de passe provisoire
- **Gestion des Rôles & Permissions** : interface toggle en temps réel, le rôle ADMIN est exclu pour éviter l'auto-attribution

### Élaboration Budgétaire (Circuit C1)
- Saisie en mode ERP : filtrage cascadant Chapitre → Article → Paragraphe, panier de saisie, batch save
- Circuit : D1 Brouillon → D2 Soumis OD → D3A Validé OD / D3B Rejeté → D4A Adopté OP / D4B Rejeté
- Motif de rejet obligatoire et visible dans le détail de la ligne

### Exécution Budgétaire (Circuit C3)
- **Liquidation** : circuit C1→C4A, imputation différée sur la ligne budgétaire à l'approbation OP
- **Suivi par Trimestre** : dotation vs exécution avec indicateurs colorés (<30% rouge, 30-70% orange, >70% vert)
- **Taux d'Exécution** : global, par trimestre, par direction, par chapitre

### Compte Fonds de Réserve
- Relevé des opérations CREDIT/DEBIT avec confirmation avant saisie
- Historique filtrable par date et type d'opération

### Supervision
- **Journal d'Audit** : toutes les actions tracées (création, modification, changement de statut)
- **Logs Serveur** : consultés dans Spring Boot Admin (hors application, voir `docs/ARCHITECTURE.md`)

---

## Circuits métier

```
C1 — ÉLABORATION BUDGÉTAIRE
  AFM/CDFM  →  Saisie (D1)
  CDFM       →  Soumet au visa         D1 → D2
  OD         →  Valide ou Rejette      D2 → D3A / D3B
  OP         →  Adopte ou Rejette      D3A → D4A / D4B
  TGE        →  Vision lecture seule des lignes D4A

C3 — LIQUIDATION
  CDFM       →  Crée la liquidation    C1
  CDFM       →  Soumet à l'OD          C1 → C2
  OD         →  Valide ou Rejette      C2 → C3A / C3B
  OP         →  Approuve ou Rejette    C3A → C4A (imputation + débit du compte) / C4B
               si le débit dépasse le solde : C4T, le TGE autorise (C4A) ou refuse (C4R)

C5 — COMPTE FONDS DE RÉSERVE
  Débit automatique à chaque liquidation approuvée (C4A)
  Opérations manuelles CREDIT/DEBIT
```

---

## Modules à venir

Aucun module en attente.
