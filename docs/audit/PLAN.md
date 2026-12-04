# Plan d'audit de sécurité SIGEFE

Plan approuvé par l'utilisateur le 2026-11-02. L'avancement est suivi dans [SUIVI.md](SUIVI.md).

## Pourquoi plusieurs phases

L'agent `security-auditor` lit au maximum 20 fichiers par audit. Le backend compte à lui seul 19 contrôleurs : un audit unique de toute l'application laisserait la plupart des points à peine survolés. L'audit est donc découpé en cinq phases, classées par risque et lancées une par une.

## Phases

### Phase 1 : authentification et configuration de sécurité

- `AuthController`, `TwoFaAdminController`, configuration Spring Security, filtre et service JWT, service de réinitialisation du mot de passe.
- `application.yml`, `application-prod.yml`, configuration CORS, Actuator et Spring Boot Admin, handler d'erreurs global.
- `git log -p` sur le commit `57ead8e` (identifiants de dev sortis du dépôt).
- Frontend : `auth.service.ts`, `auth.interceptor.ts`, fichiers `environment*.ts`.

### Phase 2 : liquidations et compte de réserve

- `LiquidationController`, `CompteReserveController`, leurs services, DTO et repositories (`@Query`).
- Points vérifiés : transitions C1→C4, validation de son propre dossier, contrôles d'appartenance à la direction (IDOR), montants en `BigDecimal`, piste d'audit.

### Phase 3 : budget, élaboration D0→D4 et exécution

- `LigneBudgetaireController`, `ExerciceBudgetaireController`, `TrimestreController`, `AmenagementBudgetaireController`, `BudgetExecutionController`, et leurs services.
- Points vérifiés : modification d'un élément validé ou figé, contrôles d'appartenance à la direction.

### Phase 4 : gestion des comptes et permissions (IAM)

- `UserController`, `RoleController`, `PermissionController`, `DirectionController`, `PosteController`, `AuditLogController`, et leurs services.
- Points vérifiés : l'ADMIN ne peut ni agir sur l'AUDITOR ni accéder au métier ; comparaison avec `docs/Comptes.md`.

### Phase 5 : frontend et dépendances

- Recherche des motifs `innerHTML`, `bypassSecurityTrust`, `localStorage`, `returnUrl`, `target="_blank"`.
- `app.routes.ts`, `angular.json` (source maps en production).
- `npm audit --omit=dev` (demande l'accès au réseau) et lecture de `pom.xml`.
- Contrôleurs restants : `Nomenclature*`, `PrestaireController`, `SpaIndexController`.

## Déroulement

1. Lancer l'agent `security-auditor` sur une seule phase.
2. Enregistrer son rapport dans `docs/audit/phase-N-rapport.md` et mettre à jour `SUIVI.md`.
3. L'utilisateur valide les constats et les lots de correctifs.
4. L'agent `senior-developer` applique les lots validés, un à la fois.
5. Passer à la phase suivante.

## Règles pour les rapports

- Constats classés par sévérité : Critique, Élevée, Moyenne, Faible.
- Chaque constat porte un identifiant (`P1-01`), un `fichier:ligne`, un scénario d'exploitation et un correctif recommandé.
- Les constats vérifiés sont distingués des suspicions à confirmer.
- Aucune valeur de secret dans les rapports : ils sont versionnés. Citer seulement le fichier et la ligne.

## Choix assumés, à ne pas signaler comme défauts

- Mot de passe de 8 caractères minimum, sans exigence supplémentaire (public peu à l'aise au clavier).
- Triggers « validé = figé » et compte de base de données dédié : discutés puis reportés le 2026-10-26.
