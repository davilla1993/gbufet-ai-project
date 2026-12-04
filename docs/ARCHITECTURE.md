# Architecture technique — SYGEFE (GBUFET)

---

## Vue d'ensemble

Monorepo de trois applications et d'un dossier de déploiement :

```
gbufet-project/
├── gbufet-app/            # Angular 21 (SPA)
├── gbufet-backend/        # Spring Boot 4.1 / Java 21 (API REST + service de l'écran en production)
├── gbufet-admin-server/   # Spring Boot Admin (supervision technique)
├── deploy/                # Images Docker, docker-compose, livraison (voir docs/DEPLOIEMENT.md)
└── .github/               # CI GitHub Actions, Dependabot
```

| Environnement | Écran | API |
|---|---|---|
| Développement | `ng serve` → `http://localhost:4200` | `http://localhost:8082/api` |
| Production | `https://appli.tresorpublic.gouv.tg/sygefe/` | `https://appli.tresorpublic.gouv.tg/sygefe/api` |

En production, l'écran Angular est construit dans l'image applicative et **servi par Spring Boot**
(même origine que l'API, `server.servlet.context-path=/sygefe`).

---

## Frontend Angular

### Organisation de `src/app/`

```
app/
├── app.ts / app.routes.ts / app.config.ts   # Racine, routes (chargées à la demande), providers
├── components/layout/                       # Sidebar (menu filtré par permissions), Header
├── core/
│   ├── components/toast/                    # Messages de succès / erreur
│   ├── guards/                              # authGuard, permissionGuard (fonctionnels)
│   ├── interceptors/                        # credentialsInterceptor (cookie), authInterceptor (401/403/500)
│   └── services/toast.service.ts
└── features/
    ├── auth/          # Connexion, 2FA, mot de passe, AuthService (signals currentUser / isAuthenticated)
    ├── iam/           # Utilisateurs, rôles & permissions, directions, postes, 2FA
    ├── budget/        # Élaboration (D0→D4), exercices, nomenclature, trimestres
    ├── execution/     # Liquidations (C1→C4), aménagements, compte Fonds d'Équipement, prestataires
    ├── reporting/     # Tableaux de bord (un par profil), reporting, états
    ├── supervision/   # Journal d'audit
    └── shared/        # ApiService, Page<T>, utilitaires (montants, impression)
```

Chaque écran volumineux est découpé en composants à responsabilité unique : page (état, actions du
circuit), tableau, formulaires, fenêtres de détail, impression, et un fichier de **règles pures**
(`*-regles.ts` : onglets, sélection, modification) partagé par la page et ses enfants.

### Patterns

- **Standalone components**, aucun NgModule ; routes en `loadComponent` (chargement à la demande).
- **Signals** pour l'état (`signal`, `computed`, `input()/output()`) ; jamais de signal en l-value dans
  un template (`[ngModel]` + `(ngModelChange)` si besoin).
- **ApiService** pour tout appel HTTP ; paramètres typés (`QueryParams`), réponses en `*DTO` (interfaces).
- **Pagination** : `Page<T>` = `{ content: T[]; page: { size, number, totalElements, totalPages } }`
  (Spring Data, sérialisation `VIA_DTO`). Les filtres (statut, direction, trimestre) sont appliqués par le
  serveur, jamais sur la seule page reçue.
- **Styles** : thème et composants communs **globaux** dans `src/styles.scss` (tableaux, modales, champs,
  boutons de ligne `.btn-row`, icônes `.mi`, utilitaires). Les fichiers de composant ne gardent que le
  spécifique ; ne pas redéfinir les classes globales.

### Routing et autorisations

```typescript
{ path: 'budget/lignes', loadComponent: () => import('…').then(m => m.ElaborationComponent),
  canActivate: [authGuard, permissionGuard], data: { permission: 'ligne:read' } }
```

- `permissionGuard` vérifie `authService.hasPermission(route.data['permission'])`.
- **Menu** : chaque entrée de la sidebar porte une `permission` ; une section sans entrée visible est masquée.
- **Vue « toutes directions »** (élaboration, tableau de bord) : permission `scope:all-directions`, la même
  que celle qu'applique le serveur.

### Authentification

```
POST /api/auth/login → corps : profil + permissions[] (jamais le jeton)
                     → Set-Cookie: GBUFET_TOKEN=<JWT>; HttpOnly; SameSite=Strict; Path=<préfixe>/api (+ Secure en prod)
GET  /api/auth/me    → appelé au démarrage (provideAppInitializer) pour restaurer la session
POST /api/auth/profil-actif → change le profil actif (rôle principal ou additionnel) : corps `{ profilPublicId }` contrôlé contre la base ; réémet le cookie et renvoie la même réponse que `/me` (profilActif, profilsDisponibles, permissions du profil actif)
POST /api/auth/logout→ efface le cookie et révoque tous les jetons de l'utilisateur (tokenVersion)
```

- Le JavaScript ne lit jamais le jeton (cookie `HttpOnly`) ; ne jamais réintroduire de jeton dans `localStorage`.
- JWT signé **HS512** (JJWT), durée 6 h sans renouvellement ; claim `ver` comparé à la base à chaque requête.
- **Profil actif** : un compte a un rôle principal et au plus un rôle additionnel, un seul profil actif à la fois (le rôle principal à la connexion). Le profil actif est un claim du jeton, revérifié côté serveur à chaque requête (il doit rester un rôle du compte, et ce rôle doit être actif). Les permissions calculées sont celles du seul profil actif ; le journal d'audit enregistre ce profil, les changements (`PROFILE_SWITCH`) et les refus.
- 2FA par email (code à 6 chiffres) activable globalement.

---

## Backend Spring Boot

### Organisation (par domaine)

```
gbufet_backend/
├── auth/          # Connexion, JWT (cookie), 2FA/OTP, mots de passe, verrouillage, limiteur
├── iam/           # Utilisateurs, rôles, permissions, garde-fous de l'administrateur
├── organisation/  # Directions, postes
├── budget/        # Exercices, lignes (circuit C1), trimestres, aménagements, exécution
├── liquidation/   # Liquidations (circuit C3, dépassement C4T) ; piece/ : pièces justificatives (fichiers)
├── compte/        # Compte Fonds d'Équipement, opérations (circuit C5), débit automatique
├── nomenclature/  # Nomenclature versionnée
├── prestataire/   # Prestataires
├── reporting/     # États et reporting
├── audit/         # Journal d'audit, statistiques
└── shared/        # Sécurité (SecurityConfig, DirectionScope), erreurs, logs (RequestIdFilter), web (SPA),
                   # stockage/ : port de stockage des fichiers et son adaptateur disque
```

Chaque domaine suit `controller / service / repository / model / dto / mapper`.

### Endpoints (préfixe `/api`)

| Route | Contenu |
|-------|---------|
| `/auth` | login, logout, me, verify-2fa, resend-otp, mot de passe |
| `/users`, `/roles`, `/permissions` | Gestion des comptes et des droits |
| `/directions`, `/postes` | Organigramme |
| `/admin/2fa` | Activation de la double authentification |
| `/exercices`, `/trimestres` | Exercices et trimestres (ouverture, clôture avec report du reliquat) |
| `/nomenclatures`, `/nomenclature-versions` | Nomenclature versionnée |
| `/lignes-budgetaires` | Lignes, saisie en lot, changements de statut |
| `/liquidations` | Liquidations, changements de statut, dépassements (C4T) ; filtre `statut` multiple |
| `/liquidations/{id}/pieces` | Pièces justificatives : liste, envoi (multipart), téléchargement, retrait |
| `/amenagements` | Virements, réaffectations, validation |
| `/compte-reserve` | Compte, relevé, opérations (saisie, soumission, validation, rejet) |
| `/prestataires` | Prestataires |
| `/audit-logs`, `/audit-logs/stats` | Journal d'audit et sa synthèse |

### Règles transverses

- **Circuits** : transitions autorisées par permissions (`WorkflowTransitions`), motif obligatoire pour les rejets.
- **Cloisonnement par direction** (`DirectionScope`) : sans `scope:all-directions`, un utilisateur ne lit et
  n'agit que sur sa direction ; les brouillons D0 ne sont visibles que des membres de leur direction.
- **Montants** en `Long` (francs CFA entiers) ; montant d'une ligne = quantité × prix unitaire en
  `BigDecimal`, arrondi au franc (voir `docs/CONVENTIONS.md`).
- **Erreurs** : `ErrorResponse` JSON (`message`, `status`, `path`, `errors`, `requestId`) ; les refus métier
  gardent leur message (403 de direction, de circuit).
- **Audit** : chaque action est tracée avec l'utilisateur et l'adresse IP réelle (en-têtes de proxys de
  confiance seulement, `TRUSTED_PROXIES`) ; les connexions sont attribuées au compte concerné.
- **Fichiers (port et adaptateur)** : le métier ne connaît que le port `StockageFichiers` (`enregistrer`,
  `ouvrir`, `supprimer`, clé opaque) ; l'adaptateur `StockageDisqueLocal` range les fichiers sous
  `app.stockage.repertoire` (volume `sygefe-pieces` en production). Changer de support (stockage objet) =
  écrire un autre adaptateur, sans toucher au métier. La base et le stockage restent d'accord grâce à
  `ApresTransaction` : fichier effacé si la transaction échoue, effacé après validation d'un retrait.
- **Pièces justificatives** : PDF, JPEG ou PNG reconnus à leur signature (jamais à l'extension ni au type
  annoncé), 5 Mo (`app.pieces.taille-max`), un fichier par pièce (contrainte d'unicité ; un envoi remplace
  l'ancien) et jamais de fichier sans numéro de pièce (`TypePiece.aUnNumero`, contrôlé à l'envoi et à la
  modification de la liquidation), nom nettoyé, empreinte SHA-256 conservée ; ajout, remplacement et retrait en brouillon (C1),
  liquidation verrouillée ; téléchargement en pièce jointe, sans cache. À l'écran, les changements de
  fichiers sont appliqués après l'enregistrement de la liquidation.
- **Performance** : relations métier `LAZY`, chargement par paquets (`default_batch_fetch_size: 100`),
  `@EntityGraph` sur l'utilisateur connecté.

### Sécurité HTTP (`SecurityConfig`)

| Chaîne | Chemins | Règles |
|---|---|---|
| Actuator | `/actuator/**` | HTTP Basic (compte dédié), lue par Spring Boot Admin ; bloquée par nginx en prod |
| API | `/api/**` | JWT en cookie, sans état ; CSP `default-src 'none'` |
| Écran | tout le reste | Fichiers Angular publics ; CSP `default-src 'self'` (styles en ligne autorisés pour Angular), en-têtes écrits dès l'entrée de la requête |

`WebConfig` sert les fichiers de l'écran et renvoie `index.html` pour les adresses de l'application
(`/elaboration`…) ; `SpaIndexController` sert la racine.

### Base de données

- PostgreSQL 14+ avec `pgcrypto`.
- Aucune donnée créée au démarrage. Base neuve : démarrer l'application une fois (Hibernate crée les
  tables), puis `docs/scripts/init.sql` (référentiels, rôles et permissions, contraintes sur les montants,
  comptes `admin` et `auditor`), puis `nomenclature_etat.sql`. Les comptes métier sont créés depuis l'écran Utilisateurs.
- Hibernate `ddl-auto: update` (ajoute colonnes et tables, ne supprime rien) : sauvegarder avant chaque
  mise à jour. Une nouvelle permission s'ajoute à `init.sql` : la base est recréée depuis ce script.

### Configuration

`application.yml` n'active que le profil `dev` ; tout est dans `application-dev.yml` (valeurs publiques) et
`application-prod.yml` (secrets sans valeur par défaut : l'application refuse de démarrer s'il en manque).
Variables de production : **`deploy/.env.example`** (liste complète et commentée).

### Logs

- Fichier `LOG_FILE_PATH`, rotation quotidienne compressée (prod : 90 jours, 2 Go au plus).
- Chaque ligne porte la **référence de requête** (`[%X{requestId}]`, `RequestIdFilter`), reprise de nginx
  (`$request_id`), renvoyée dans `X-Request-Id`, `ErrorResponse.requestId` et le message d'erreur de l'écran.

### Supervision technique (Spring Boot Admin)

`gbufet-admin-server` (port 8090) : état, métriques, JVM, journaux et niveaux de log à chaud. Le backend
s'y enregistre et expose `/actuator/health,info,metrics,httpexchanges,loggers,logfile` (plus `env` en dev).
En dev : lancer l'admin-server puis le backend, tableau de bord sur `http://localhost:8090`.

---

## Déploiement

Trois conteneurs (`deploy/docker-compose.yml`) : `sygefe-app` (écran + API, non publié), `sygefe-nginx`
(point d'entrée appelé par le proxy central de la DGTCP, qui gère le HTTPS), `sygefe-admin`. Base PostgreSQL
sur un serveur dédié. Images construites par `deploy/build-images.sh <version>` et livrées en `.tar`.
Procédure : **`docs/DEPLOIEMENT.md`**.

## Intégration continue

`.github/workflows/ci.yml` à chaque push et pull request sur `master` : backend (`mvnw verify` avec
PostgreSQL de service), admin-server, frontend (build de production + `npm audit --audit-level=high`),
construction des trois images et `nginx -t`. Dependabot propose chaque semaine les mises à jour
(sans montée majeure ni changement de version de Java, Node ou nginx de développement).

---

## Thème UI

| Token | Valeur | Usage |
|-------|--------|-------|
| `--primary` | `#0A4275` | Bleu DGTCP |
| `--gold` | `#D4A017` | Accents |
| `--success` / `--warning` / `--danger` / `--info` | vert / orange / rouge / bleu | Statuts |
| `--font-num` | Inter, chiffres tabulaires | Montants et codes (`.font-mono`) |
| `--sidebar-width` / `--header-height` | `250px` / `64px` | Mise en page |

- Police **Inter** et icônes **Material Icons Round**, embarquées (aucun appel externe).
- Composants globaux : `.card`, `.data-table` (lignes alternées, ligne cochée `.row-selected`), modales
  (`.modal-backdrop`, `.modal-dialog`, `.modal-icon` colorée selon l'action), `.form-input`, `.btn-row`, `.mi`.
- Impression : A4, menu et en-tête masqués, `.print-only` pour les éléments imprimés seulement.
