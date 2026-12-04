# CLAUDE.md — Guide de contexte projet pour Claude Code

Ce fichier donne à Claude Code le contexte nécessaire pour travailler efficacement sur SYGEFE AI sans re-dériver le contexte à chaque session.

---

## Projet

**SYGEFE AI** — projet du mémoire de Master 2 IA & Big Data : un assistant IA (RAG + appel d'outils) ajouté à SYGEFE.  
Soutenance visée : septembre-octobre 2027 ; objectif « système évalué » fin juin 2027. Accord de la hiérarchie DGTCP obtenu.

Ce dépôt part d'une **copie de SYGEFE 1.0.0** (projet `gbufet-project`, livré à la DGTCP pour la production).
Les deux dépôts sont indépendants : la version DGTCP ne reçoit rien de l'IA ; un correctif de la version DGTCP utile ici se reporte à la main.

**Application support** : GBUFET — Gestion du Budget du Fonds d'Équipement du Trésor (nom affiché : **SYGEFE**), DGTCP Togo.
Elle couvre le cycle budgétaire complet — élaboration, exécution, compte de réserve, supervision.

---

## Module IA (`gbufet-ai/`)

Documentation de référence dans `gbufet-ai/docs/` — commencer par `NOTE_DE_CADRAGE.md`.

**Périmètre figé à 5 fonctions** (aucune autre avant leur évaluation) :

| | Fonction | Moyen |
|---|---|---|
| F1 | Support utilisateur | RAG sur la documentation de SYGEFE |
| F2 | Législation financière | RAG sur lois, décrets, arrêtés, directives UEMOA, citation obligatoire |
| F3 | Rapports prévus | Appel des états existants |
| F4 | Rapports non prévus | Combinaison d'outils de requête contrôlés (pas de SQL libre) |
| F5 | Projections | Calcul statistique par le code, explication par le modèle |

**Principes non négociables** :
- Le modèle ne produit jamais un chiffre : tout montant vient d'un outil.
- Toute affirmation juridique est sourcée (texte, article, date) ; sans source, « je ne sais pas ».
- Les droits de l'utilisateur connecté s'appliquent (jeton relayé, permission `assistant:use`).
- Lecture seule : l'assistant ne crée, ne modifie, ne valide rien.
- Modèle local (Ollama) : aucune donnée ne part vers un service extérieur.
- **Données fictives uniquement** (au moins 3 exercices simulés) : aucune donnée réelle de la DGTCP.

**Stack IA prévue** : service Python FastAPI à côté du backend, Ollama, pgvector, OCR Tesseract (à confirmer).
L'état d'avancement suit `gbufet-ai/docs/CALENDRIER.md` ; chaque décision va dans `gbufet-ai/docs/JOURNAL_DECISIONS.md`.

---

## Stack technique

| Couche | Technologie |
|--------|-------------|
| Frontend | Angular 21, TypeScript 5.9, Standalone Components, Signals |
| Backend | Spring Boot 4.2.0, Java 21 |
| Sécurité | Spring Security 7, JWT stateless (HS512, JJWT) en cookie HttpOnly |
| Base de données | PostgreSQL 14+ avec `pgcrypto` (BCrypt) |
| ORM | Spring Data JPA / Hibernate |
| Build frontend | Vite via Angular CLI 21 |
| Build backend | Maven |
| Tests | Vitest 4 + jsdom 27 |

Démarrage dev : backend `localhost:8082`, frontend `localhost:4200`.  
`environment.ts` pointe sur `http://localhost:8082/api`.

---

## Structure monorepo

```
gbufet-ai-project/
├── CLAUDE.md                    ← ce fichier
├── README.md                    ← documentation générale (stack, install, rôles)
├── gbufet-ai/                   ← Module IA du mémoire (docs/ pour l'instant, puis service FastAPI)
├── gbufet-app/                  ← Frontend Angular
│   └── src/app/
│       ├── app.routes.ts        ← routing (guards + permissions)
│       ├── app.config.ts        ← providers, interceptors
│       ├── components/layout/   ← Sidebar, Header
│       ├── core/
│       │   ├── guards/          ← authGuard, permissionGuard
│       │   ├── interceptors/    ← authInterceptor (JWT + erreurs HTTP)
│       │   └── services/        ← ToastService
│       └── features/
│           ├── auth/            ← login, AuthService, JWT
│           ├── iam/             ← users, roles, permissions, directions, postes
│           ├── budget/          ← élaboration D0→D4, exercices, nomenclature
│           ├── execution/       ← liquidation C1→C4, compte réserve, prestataires
│           ├── cloture/         ← écran « Clôtures » : trimestres, visas (CDFM, TGE), clôture de l'exercice
│           ├── reporting/       ← dashboard, reporting, reporting-display
│           ├── supervision/     ← journal d'audit (logs techniques : Spring Boot Admin, hors application)
│           └── shared/          ← ApiService, Page<T>
├── gbufet-backend/              ← Backend Spring Boot
└── docs/                        ← Documentation technique
    ├── ARCHITECTURE.md
    ├── WORKFLOWS.md
    ├── PERMISSIONS.md
    ├── CONVENTIONS.md
    ├── Comptes.md               ← matrice rôles/permissions (source de vérité)
    ├── DEPLOIEMENT.md           ← procédure de déploiement (Docker)
    ├── USER_GUIDE.md            ← guide utilisateur (profils métier, sans détail technique)
    └── formation/               ← supports de formation
        ├── GUIDE_EXPLOITATION.md          ← guide de l'Administrateur et de l'Auditeur (permissions une à une)
        └── Guide Utilisateur - SYGEFE.*   ← guide Word (conversion de USER_GUIDE.md + captures) et son PDF
```

---

## Fichiers clés à connaître

| Fichier | Rôle |
|---------|------|
| `gbufet-app/src/app/app.routes.ts` | Toutes les routes avec guards et `data.permission` |
| `features/auth/services/auth.service.ts` | JWT, login/logout, `hasPermission()`, signals `currentUser` / `isAuthenticated` |
| `features/shared/services/api.service.ts` | Wrapper HTTP (le JWT voyage dans un cookie HttpOnly, joint par `credentialsInterceptor`) |
| `core/guards/permission.guard.ts` | Vérifie `route.data['permission']` via `authService.hasPermission()` |
| `core/interceptors/auth.interceptor.ts` | Gère 401 (logout), 403 (toast), 500+ (toast) |
| `components/layout/sidebar.ts` | Navigation filtrée par permissions (`permission` sur chaque entrée, même valeur que la route) |
| `src/styles.scss` | Thème global sobre aux couleurs DGTCP (classes utilitaires, sans effet de verre ni dégradé) |
| `docs/PERMISSIONS.md` | Matrice rôles × permissions |
| `docs/WORKFLOWS.md` | Circuits métier C1/C3/C5 avec transitions et acteurs, clôtures à plusieurs visas |
| `docs/TASKS.md` | Chantiers en cours (aucun au 2026-11-18) ; chantiers terminés dans `docs/archive/` |

---

## Architecture Angular

### Patterns obligatoires

- **Standalone Components** : tous les composants sont `standalone: true`, pas de NgModule
- **Signals** : état local via `signal<T>()`, dérivé via `computed()` — ne jamais utiliser un signal comme l-value dans un template
- **Functional guards** : `CanActivateFn` (pas de classes)
- **Functional interceptors** : `HttpInterceptorFn`
- **ApiService** : utiliser toujours `ApiService` (pas `HttpClient` directement dans les composants)
- **DTOs typés** : tout échange avec l'API passe par des interfaces TypeScript nommées `*DTO`

### Authentification & autorisation

Le JWT est dans un cookie `HttpOnly` posé par le serveur (`GBUFET_TOKEN`) : le frontend ne le lit **jamais**.
Le profil (`currentUser` : rôles, permissions, direction) vient du corps des réponses de login / `GET /api/auth/me`,
appelé au démarrage (`provideAppInitializer`). Ne jamais réintroduire de jeton dans `localStorage`.

Un compte a un rôle principal et au plus un rôle additionnel ; un seul profil est actif à la fois (claim du jeton, revérifié côté serveur à chaque requête). Les permissions sont celles du seul profil actif ; le changement passe par `POST /api/auth/profil-actif` (menu du compte, en-tête).

`AuthService.hasPermission('entité:action')` est la méthode de référence pour toute vérification côté template ou composant.

La sidebar filtre chaque entrée par **permission** (la même que `data.permission` de la route) — jamais par nom de rôle.

### Routes protégées

```typescript
{ path: 'ma-route', component: MonComponent,
  canActivate: [authGuard, permissionGuard],
  data: { permission: 'entité:action' } }
```

---

## Thème UI

- **Couleurs** : Primary `#0A4275` (bleu DGTCP), Gold `#D4A017` (accents), BG `#F5F7FA`
- **Font** : Inter (Google Fonts) ; montants en chiffres tabulaires (`.font-mono`, `--font-num`)
- **Icônes** : Material Icons Round
- **Classes** : `.card`, `.btn-primary`, `.data-table`, `.badge-*`, modales (`.modal-backdrop`, `.modal-dialog`, `.modal-icon`), champs (`.form-input`), icônes (`.mi`) — toutes globales dans `styles.scss`, ne pas les redéfinir dans les composants
- **Sidebar** : 250px fixe, header 64px (`--sidebar-width`, `--header-height`)
- **Print** : A4 portrait, sidebar/header masqués, `.print-only`

---

## Rôles métier

| Rôle | Libellé | Responsabilité principale |
|------|---------|-------------------------|
| `REF` | Référent budgétaire | Saisie des brouillons de sa direction (D0) |
| `DIRECTEUR` | Directeur de direction | Saisie et soumission des brouillons de sa direction (D0→D1) |
| `AFM` | Agent Finances et Matériel | Saisie prévisions, prix, correction des lignes rejetées |
| `CDFM` | Chef Division Finances et Matériel | Saisie + soumission (D1→D2, C1→C2), correction des lignes rejetées, visa « budget » des clôtures (trimestre, exercice) |
| `OD` | Ordonnateur Délégué | Visa budget (D2→D3A/D3B), validation liquidations (C2→C3A/C3B), ouverture et clôture des trimestres et de l'exercice (clôture après visas) |
| `OP` | Ordonnateur Principal | Adoption budget (D3A→D4A), approbation liquidations (C3A→C4A) |
| `TGE` | Trésorier Général de l'État | Lecture budget adopté, gestion compte Fonds d'Équipement, visa « compte » de la clôture d'un exercice |
| `FONDE` | Fondé de pouvoir | Mêmes permissions que le TGE |
| `ACF` | Agent Consignation des Fonds | Consultation et saisie des opérations du compte Fonds d'Équipement |
| `CDCF` | Chef Division Consignation des Fonds | Opérations du compte Fonds d'Équipement |
| `ADMIN` | Administrateur | Gestion IAM uniquement (pas d'accès métier) |
| `AUDITOR` | Auditeur | Lecture seule : journal d'audit uniquement (menu Supervision) |

Voir `docs/PERMISSIONS.md` pour la matrice complète rôle × permission.

---

## Conventions de code

Voir `docs/CONVENTIONS.md` pour les règles détaillées. Points essentiels :

- Nommer les fichiers en kebab-case : `mon-composant.ts`, `mon-composant.html`, `mon-composant.scss`
- Les services sont `providedIn: 'root'`
- Les DTOs sont des `interface` (pas des `class`)
- Ne pas utiliser `ngModel` avec des Signals — binding via getter/setter ou `FormControl`
- Pagination : utiliser l'interface `Page<T>` de `shared/models/pagination.model.ts`

---

## Modules à venir (backlog)

Le module IA, phase par phase : voir `gbufet-ai/docs/CALENDRIER.md`.

---

## Habitudes de travail

- Toujours converser en français.
- Ne jamais committer sans demande explicite ; commits directs sur `master`, sans branche.
- Projet académique : ne pas parler de mise en production DGTCP, c'est le rôle de `gbufet-project`.

---

## Documentation complémentaire

- `docs/ARCHITECTURE.md` — architecture frontend et backend détaillées
- `docs/WORKFLOWS.md` — circuits métier avec diagrammes
- `docs/PERMISSIONS.md` — matrice complète rôles × permissions
- `docs/CONVENTIONS.md` — conventions de code Angular