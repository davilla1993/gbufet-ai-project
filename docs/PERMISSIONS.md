# Matrice des rôles et permissions — GBUFET

---

## Permissions disponibles (54 au total)

Source de vérité : `docs/scripts/init.sql` (sections 1 et 5). Ce tableau et la matrice ci-dessous en sont générés ;
les rôles peuvent ensuite être ajustés depuis l'écran Rôles, la base fait alors foi.

Convention : `entité:action`

| Permission | Description |
|-----------|-------------|
| `2fa:manage` | Gérer la double authentification |
| `amenagement:read` | Voir l'écran des aménagements budgétaires |
| `amenagement:validate` | Valider ou rejeter les aménagements budgétaires |
| `audit:read` | Consulter le journal d'audit |
| `budget:adopt` | Adopter définitivement le budget |
| `budget:corriger-rejet` | Corriger une ligne budgétaire rejetée (nouvelle ligne à soumettre) |
| `budget:create` | Saisir des prévisions budgétaires |
| `budget:review` | Modifier ou supprimer une ligne saisie (D1) avant sa transmission ; imprimer l'état pour le comité de direction |
| `budget:submit` | Soumettre des prévisions pour validation |
| `budget:transmit` | Transmettre les prévisions saisies à l'OD (D1 vers D2) |
| `budget:validate` | Viser ou rejeter les prévisions budgétaires soumises (D2) |
| `cloture:read` | Voir l'écran des clôtures (trimestres et exercice) |
| `cloture:visa-budget` | Viser la clôture d'un trimestre ou d'un exercice, côté budget |
| `cloture:visa-compte` | Viser la clôture d'un exercice, côté compte Fonds d'Équipement |
| `compte:overdraft` | Autoriser le dépassement du solde du compte Fonds d'Équipement |
| `compte:read` | Lire le compte Fonds d'Équipement |
| `compte:submit` | Soumettre des opérations du compte Fonds d'Équipement |
| `compte:validate` | Valider des opérations du compte Fonds d'Équipement |
| `compte:write` | Gérer le compte Fonds d'Équipement |
| `dashboard:admin` | Voir le tableau de bord administration |
| `dashboard:auditor` | Voir le tableau de bord supervision |
| `dashboard:compte` | Accéder au tableau de bord du compte Fonds d'Équipement |
| `dashboard:direction` | Voir le tableau de bord de direction |
| `dashboard:global` | Voir le tableau de bord global |
| `direction:read` | Lire les directions |
| `direction:write` | Gérer les directions (Administrateur) |
| `exercice:display` | Créer, modifier et clôturer les exercices budgétaires |
| `exercice:read` | Lire les exercices budgétaires |
| `ligne:historique` | Consulter l'historique d'une ligne budgétaire |
| `ligne:read` | Lire les lignes budgétaires |
| `liquidation:approve` | Approuver définitivement des liquidations |
| `liquidation:read` | Lire les liquidations |
| `liquidation:submit` | Soumettre des liquidations pour validation |
| `liquidation:validate` | Valider des liquidations |
| `liquidation:write` | Gérer les liquidations |
| `menu:admin` | Accéder au menu Administration |
| `menu:settings` | Accéder au menu Paramétrage système (nomenclature, prestataires) |
| `menu:supervision` | Accéder au menu Supervision |
| `nomenclature:read` | Lire la nomenclature budgétaire |
| `nomenclature:write` | Gérer la nomenclature budgétaire |
| `poste:read` | Lire les postes |
| `poste:write` | Gérer les postes |
| `prestataire:read` | Lire les prestataires |
| `prestataire:write` | Gérer les prestataires |
| `reporting:read` | Accéder au module de reporting |
| `role:read` | Lire les rôles et permissions |
| `role:write` | Gérer les rôles et permissions |
| `saisie:controle` | Ouvrir et fermer les saisies budgétaires des directions |
| `saisie:hors-delai` | Saisir des prévisions budgétaires saisies fermées |
| `scope:all-directions` | Accéder aux données budgétaires de toutes les directions |
| `trimestre:write` | Gérer l'ouverture et la fermeture des trimestres |
| `user:read` | Lire les utilisateurs |
| `user:write` | Gérer les utilisateurs |
| `virement:write` | Saisir des aménagements (virements et réaffectations) |

---

## Matrice rôle × permissions

### Rôles métier

| Permission | REF | DIRECTEUR | AFM | CDFM | OD | OP | TGE | FONDE | CDCF | ACF |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| `amenagement:read` |   |   |   | ✓ | ✓ |   |   |   |   |   |
| `amenagement:validate` |   |   |   |   | ✓ |   |   |   |   |   |
| `budget:adopt` |   |   |   |   |   | ✓ |   |   |   |   |
| `budget:corriger-rejet` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `budget:create` | ✓ | ✓ | ✓ | ✓ |   |   |   |   |   |   |
| `budget:review` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `budget:submit` |   | ✓ |   | ✓ |   |   |   |   |   |   |
| `budget:transmit` |   |   |   | ✓ |   |   |   |   |   |   |
| `budget:validate` |   |   |   |   | ✓ |   |   |   |   |   |
| `cloture:read` |   |   |   | ✓ | ✓ |   | ✓ | ✓ |   |   |
| `cloture:visa-budget` |   |   |   | ✓ |   |   |   |   |   |   |
| `cloture:visa-compte` |   |   |   |   |   |   | ✓ | ✓ |   |   |
| `compte:overdraft` |   |   |   |   |   |   | ✓ | ✓ |   |   |
| `compte:read` |   |   |   |   | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `compte:submit` |   |   |   |   |   |   |   |   | ✓ |   |
| `compte:validate` |   |   |   |   |   |   | ✓ | ✓ |   |   |
| `compte:write` |   |   |   |   |   |   |   |   | ✓ | ✓ |
| `dashboard:compte` |   |   |   |   |   |   | ✓ | ✓ | ✓ | ✓ |
| `dashboard:direction` | ✓ | ✓ |   |   |   |   |   |   |   |   |
| `dashboard:global` |   |   | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |   |
| `direction:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `exercice:display` |   |   |   |   | ✓ |   |   |   |   |   |
| `exercice:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `ligne:historique` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |   |   |   |   |
| `ligne:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |   |   |   |   |
| `liquidation:approve` |   |   |   |   |   | ✓ |   |   |   |   |
| `liquidation:read` |   |   |   | ✓ | ✓ | ✓ |   |   |   |   |
| `liquidation:submit` |   |   |   | ✓ |   |   |   |   |   |   |
| `liquidation:validate` |   |   |   |   | ✓ |   |   |   |   |   |
| `liquidation:write` |   |   |   | ✓ |   |   |   |   |   |   |
| `menu:settings` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `nomenclature:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `nomenclature:write` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `prestataire:read` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `prestataire:write` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `reporting:read` |   |   |   | ✓ | ✓ | ✓ |   |   |   |   |
| `saisie:controle` |   |   |   | ✓ |   |   |   |   |   |   |
| `saisie:hors-delai` |   |   | ✓ | ✓ |   |   |   |   |   |   |
| `scope:all-directions` |   |   | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |   |
| `trimestre:write` |   |   |   |   | ✓ |   |   |   |   |   |
| `virement:write` |   |   |   | ✓ |   |   |   |   |   |   |

**Le CDFM voit tout ce que voit l'AFM** (consultation et menus). **Nomenclature : écriture réservée à l'AFM et au CDFM.** Toute écriture (création, modification, suppression d'éléments ; création, duplication et activation de versions) exige `nomenclature:write`, attribuée dans `init.sql` à l'AFM et au CDFM seulement. Les lectures restent sous `nomenclature:read`.

### Rôles système

| Permission | ADMIN | AUDITOR |
|---|:-:|:-:|
| `2fa:manage` | ✓ |   |
| `audit:read` |   | ✓ |
| `dashboard:admin` | ✓ |   |
| `dashboard:auditor` |   | ✓ |
| `direction:read` | ✓ |   |
| `direction:write` | ✓ |   |
| `menu:admin` | ✓ |   |
| `menu:supervision` |   | ✓ |
| `poste:read` | ✓ |   |
| `poste:write` | ✓ |   |
| `role:read` | ✓ |   |
| `role:write` | ✓ |   |
| `scope:all-directions` | ✓ |   |
| `user:read` | ✓ |   |
| `user:write` | ✓ |   |

---

## Permissions de navigation (sidebar)

| Menu / Section | Permission / Condition |
|---------------|----------------------|
| Tableau de Bord | Toujours visible (authentifié) |
| Élaboration Budgétaire | `ligne:read` |
| Exécution Budgétaire | `liquidation:read` |
| Compte Fonds d'Équipement | `compte:read` |
| Reporting & Rapports | `reporting:read` |
| Paramétrage Système | `menu:settings` (AFM, CDFM) |
| Aménagement budgétaire (entrée) | `amenagement:read` |
| Administration | `menu:admin` |
| Supervision | `menu:supervision` ou `audit:read` |

---

## Comptes par défaut (dev)

| Username | Mot de passe | Rôle |
|----------|-------------|------|
| `admin` | voir `docs/scripts/init.sql` | ADMIN |
| `auditor` | voir `docs/scripts/init.sql` | AUDITOR |

> Créés par `init.sql` (direction DSIT, poste Informaticien), avec `first_login = true` : mots de passe à
> changer à la première connexion.

---

## Notes importantes

- Le rôle `ADMIN` n'a pas accès aux modules métier (budget, exécution, compte) — il gère uniquement IAM
- Le rôle `AUDITOR` est en lecture seule : journal d'audit uniquement (menu Supervision), sans accès aux données métier. Le monitoring
  technique (logs applicatifs, statut up/down) est désormais assuré par Spring
  Boot Admin, hors périmètre des permissions applicatives (accès séparé, voir
  `docs/ARCHITECTURE.md`)
- Un utilisateur a un rôle principal et au plus un rôle additionnel (délégation)
- **Profil actif** : un seul profil est actif à la fois (le rôle principal à la connexion ; changement par `POST /api/auth/profil-actif`, depuis le menu du compte). Les permissions effectives sont celles du seul profil actif, pas la somme des rôles du compte. Il n'existe plus de raccourci « valider directement au niveau final » : un OD avec le rôle additionnel OP vise sous OD, puis passe au profil OP pour adopter ou approuver. Un compte dont le rôle principal est désactivé ne peut plus se connecter
- Garde-fous de l'administrateur, appliqués par le serveur (`AdminSafeguards`) :
  - le rôle `ADMIN` ne peut recevoir que les 12 permissions de gestion (comptes, référentiels) : ni `audit:read` ni `menu:supervision` ;
  - `ADMIN` ne se cumule avec aucun autre rôle (ni délégation pour un administrateur, ni `ADMIN` en délégation) ;
  - un administrateur ne modifie ni son propre rôle, ni ses délégations, ni son état, ni son mot de passe depuis l'écran Utilisateurs ;
  - les mots de passe provisoires partent par email à l'agent : l'administrateur ne les voit jamais ;
  - **l'auditeur est hors de portée de l'administrateur** (séparation des tâches) : comptes auditeur en lecture
    seule (profil, rôle, délégations, état, mot de passe, déverrouillage), rôle `AUDITOR` non attribuable
    (création, rôle principal, délégation), permissions et état du rôle `AUDITOR` non modifiables. Le compte
    auditeur se gère dans la base : `docs/scripts/auditeur.sql`
- Règles de l'attribution des permissions et des rôles, appliquées par le serveur :
  - **non-cumul** (toujours contrôlé sur l'ensemble des rôles du compte, même si un seul profil est actif) : un même rôle (ou un même compte, rôles additionnels compris) ne reçoit pas certaines paires de permissions, pour séparer la saisie de la validation. Paires refusées : `virement:write` avec `amenagement:validate` ; `liquidation:write` avec `liquidation:validate` ou `liquidation:approve` ; `compte:write` avec `compte:validate` ; `budget:create` avec `budget:validate` ou `budget:adopt` ; `budget:corriger-rejet` avec `budget:validate` ou `budget:adopt` ; `liquidation:write` avec `compte:overdraft` ; `cloture:visa-budget` avec `trimestre:write` ou `exercice:display`, et `cloture:visa-compte` avec `exercice:display` (celui qui vise ne clôture pas). Aménagements : `amenagement:read` ouvre l'écran, `virement:write` saisit (CDFM), `amenagement:validate` valide ou rejette (OD) ;
  - **familles réservées** : les permissions `user:*`, `role:*`, `poste:*`, `direction:write`, `2fa:manage`, `dashboard:admin` et `menu:admin` ne s'attribuent qu'au rôle `ADMIN` (famille `IAM_ONLY`) ; `audit:read`, `menu:supervision` et `dashboard:auditor` ne s'attribuent jamais par l'application (famille `AUDIT_ONLY`). L'administrateur garde la main sur les permissions métier des rôles métier ;
  - **adresse email non modifiable** une fois le compte créé ;
  - **rôle inactif sans effet** : il ne donne plus aucune permission et n'est plus attribuable ;
  - **rôle `ADMIN` non désactivable** ; `user:write` et `role:write` ne peuvent pas lui être retirés ;
  - **interdiction de traiter son propre dossier** (validation, adoption, approbation) : voir `docs/WORKFLOWS.md`.
- Permissions sans effet (`ligne:write`, `transfert:write`, `reaffectation:write`, `exercice:write`, `trimestre:display`) : supprimées le 2026-11-18. Les lignes budgétaires se contrôlent par `budget:create`, les exercices par `exercice:display`.
- Toute vérification de permission côté frontend passe par `AuthService.hasPermission('entité:action')`