# Audit de sécurité SIGEFE : phase 5, frontend, dépendances et contrôleurs restants

Date : 2026-11-05. Rapport de l'agent `security-auditor`. Périmètre :
- frontend `gbufet-app/src` (motifs à risque, routes, sidebar, exports CSV, écrans IAM) ;
- `angular.json`, `npm audit --omit=dev` et `gbufet-backend/pom.xml` ;
- `NomenclatureController`, `NomenclatureVersionController`, `PrestaireController` et `SpaIndexController`, avec leurs services.

`BE/` = `gbufet-backend/src/main/java/com/dgtcp/gbufet_backend` ; `FE/` = `gbufet-app/src/app`.

**Statuts :**
- **Vérifié** : constaté à la lecture du code, non rejoué à l'exécution.
- **À confirmer** : dépend d'un comportement d'exécution ou d'un fichier non lu.

## 1. Synthèse

| Gravité | Nombre | Constats |
|---|---:|---|
| Critique | 0 | |
| Élevée | 0 | |
| Moyenne | 6 | P5-01 à P5-06 |
| Faible | 4 (dont 1 regroupé) | P5-07 à P5-10 |

Le frontend est sain sur les motifs classiques : aucun `bypassSecurityTrust` ni `eval`, aucun jeton dans le stockage du navigateur, aucun `returnUrl`, un seul `[innerHTML]` aux données échappées, et toutes les routes métier portent `authGuard` et `permissionGuard`. `npm audit` ne signale aucune vulnérabilité.

Les défauts se concentrent ailleurs :
1. **Nomenclature.** Cinq rôles métier, dont l'agent de direction, peuvent activer une version, ce qui archive définitivement la version en cours, et ajouter des éléments à la version active. Une ligne budgétaire peut être imputée sur un élément d'une version archivée ou en brouillon.
2. **Prestataires.** La suppression pose un indicateur que personne ne lit : un prestataire « supprimé » reste listé et accepté sur une nouvelle liquidation. Sa modification réécrit l'identité du bénéficiaire de dossiers déjà approuvés, sans avant/après au journal.
3. **Exports CSV et création de compte.** Les exports CSV ne neutralisent pas les formules. La création d'un compte avec délégations se fait en deux appels, sans atomicité.

**Points hérités :**

| # | Point | Réponse | Constat |
|---|---|---|---|
| 1 | Liste de prestataires du formulaire de liquidation limitée à 200 | Confirmé. Elle inclut en plus les prestataires supprimés | P5-09 |
| 2 | `delete` d'exercice côté Angular | Méthode présente dans le service, sans appelant : code mort | P5-10 a |
| 3 | Création d'un compte en deux appels | Confirmé. La modification se fait en trois appels non atomiques | P5-06 |
| 4 | Écrans IAM : refus affichés, AUDITOR et rôles inactifs non proposés | Conformes | Section 3 |
| 5 | Masquages d'`elaboration.ts`, `amenagement.ts` et `exercices.ts` | Non examiné (budget atteint) | Section 7 |
| 6 | Brouillon modifiable par un autre que son créateur | Non examiné | Section 7 |
| 7 | Règles propres au module prestataire (P2-08) | Plusieurs défauts | P5-03, P5-04, P5-08 |

## 2. Constats

### Moyenne

#### P5-01 : nomenclature activable et modifiable par cinq rôles métier, dont l'agent de direction (OWASP A01, CWE-269) — Vérifié

- **Emplacement :** `BE/nomenclature/controller/NomenclatureVersionController.java:34-49` (`create`, `duplicate`, `activate` sous `nomenclature:write`) ; `BE/nomenclature/service/NomenclatureVersionService.java:100-124` ; `BE/nomenclature/service/NomenclatureService.java:69-76` (ajout permis sur une version ACTIVE) ; `docs/scripts/init.sql:139`, `:147-148`, `:157`, `:172`, `:183` ; `docs/PERMISSIONS.md:98`.
- **Constat :** tout détenteur de `nomenclature:write` peut activer une version en brouillon, même vide. L'activation archive la version active, qui ne peut plus être réactivée (`:104-106`). Ces détenteurs peuvent aussi ajouter des éléments à la version ACTIVE, commune à toutes les directions.
- **Scénario :** un agent de direction crée une version vide et l'active. La saisie des prévisions est bloquée pour toutes les directions jusqu'à ce qu'un autre utilisateur duplique l'ancienne version et l'active.
- **Correctif :** selon D1.

#### P5-02 : ligne budgétaire imputable sur un élément d'une version non active (CWE-840) — Vérifié

- **Emplacement :** `BE/budget/service/LigneBudgetaireService.java:108-110` (`create`), `:319-320` (`update`).
- **Constat :** l'élément est résolu par son `publicId`, sans contrôle du statut de sa version ni de son niveau.
- **Scénario :** un appel direct à l'API impute une ligne sur un élément d'une version archivée ou d'un brouillon. Les états mélangent deux nomenclatures, et l'élément du brouillon n'est plus modifiable.
- **Correctif :** refuser en `create` et `update` un élément dont la version n'est pas ACTIVE, et un élément qui n'est pas du niveau attendu (à confirmer).

#### P5-03 : suppression d'un prestataire sans effet (CWE-840, CWE-672) — Vérifié

- **Emplacement :** `BE/prestataire/service/PrestaireService.java:50-57`, `:29-38` ; `BE/shared/model/BaseEntity.java:44-48` ; `BE/liquidation/service/LiquidationService.java:168-172` ; `BE/prestataire/dto/PrestaireDTO.java`.
- **Constat :** la suppression pose seulement `deleted = true`, sans `deletedAt` ni `deletedBy`. Le prestataire reste `active = true`, apparaît dans la liste et dans le formulaire de liquidation, et reste accepté sur un nouveau dossier. Une double suppression réussit deux fois.
- **Scénario :** le CDFM supprime un prestataire écarté. Un agent le choisit encore, et le dossier suit le circuit jusqu'au débit. La décision de phase 2 sur les prestataires désactivés est contournée.
- **Correctif :** selon D2.

#### P5-04 : identité d'un prestataire réécrite sur des dossiers approuvés, sans avant/après au journal (OWASP A09, CWE-778, CWE-840) — Vérifié

- **Emplacement :** `BE/prestataire/service/PrestaireService.java:59-81`.
- **Constat :** tous les champs d'identité sont réécrits sans regarder les dossiers rattachés, sans verrou, et le journal ne garde que le nouveau nom.
- **Scénario :** après le débit d'un dossier, un détenteur de `prestataire:write` remplace la dénomination et l'identifiant fiscal. Les écrans affichent un autre bénéficiaire, et le journal ne permet pas de retrouver le nom d'origine.
- **Correctif :** selon D2 ; dans tous les cas, avant/après au journal et verrou avant modification.

#### P5-05 : injection de formules dans les exports CSV (CWE-1236) — Vérifié pour le code

- **Emplacement :** `FE/features/reporting/components/reporting/reporting.ts:354-367` (aucun échappement) ; `FE/features/supervision/components/audit/audit.ts:271-275` (guillemets gérés, formules non).
- **Constat :** les libellés du reporting viennent des saisies des directions ; le journal contient des noms d'entités saisis.
- **Scénario :** une activité dont le libellé commence par `=HYPERLINK(...)` s'exécute dans Excel quand l'OP ouvre l'export.
- **Correctif :** fonction partagée `csvCell()` dans `FE/features/shared/utils/` : apostrophe devant toute valeur texte qui commence par `= + - @ \t \r`, guillemets autour des valeurs qui contiennent `;`, `"`, `\n` ou `\r`, montants laissés tels quels. Ajouter `URL.revokeObjectURL` dans `reporting.ts`.

#### P5-06 : création et modification d'un compte non atomiques (CWE-362, CWE-754) — Vérifié

- **Emplacement :** `FE/features/iam/components/users/users.ts:293-298` (création puis `updateAdditionalRoles`), `:274-279` (modification en trois appels) ; `BE/iam/dto/UserCreateDTO.java`.
- **Constat :** si une délégation est refusée, le compte existe déjà avec son seul rôle principal et le mot de passe provisoire est envoyé. Un nouvel enregistrement est refusé pour doublon. En modification, un échec intermédiaire laisse un compte à moitié modifié.
- **Correctif :** rôles additionnels dans `UserCreateDTO`, tous les rôles contrôlés avant tout enregistrement, dans une seule transaction, email envoyé après ; pour la modification, endpoint unique ou validation de l'ensemble avant le premier enregistrement ; un seul appel côté Angular.

### Faible

#### P5-07 : intégrité de l'arbre de nomenclature (CWE-20, CWE-362) — Vérifié, sauf mention

- **Emplacement :** `BE/nomenclature/service/NomenclatureService.java:81-85`, `:111-117`, `:120-121`, `:127-136` ; `BE/nomenclature/dto/NomenclatureDTO.java:15-24` ; `BE/nomenclature/service/NomenclatureVersionService.java:100-119`.
- a. Parent d'une autre version, ou l'élément lui-même ; cycle possible en modification.
- b. `niveau` sans `@NotNull`, sans borne, sans cohérence avec le parent ; `code` sans `@Size(max = 20)`.
- c. Activation sans verrou : deux versions ACTIVE possibles (à confirmer).
- d. Suppression d'un élément qui a des enfants non contrôlée ; pas d'avant/après au journal.
- **Correctif :** parent de la même version, hors de l'élément et de ses descendants ; `niveau = parent.niveau + 1` ; bornes ; verrou à l'activation ; refus explicite si enfants ; avant/après.

#### P5-08 : validation du prestataire incomplète (CWE-20) — Vérifié, sauf mention

- **Emplacement :** `BE/prestataire/dto/PrestaireDTO.java:30-52` ; `BE/prestataire/model/Prestataire.java:27`, `:55` ; `BE/prestataire/service/PrestaireService.java:76`.
- a. Aucun `@Size`.
- b. `identifiantFiscal` unique alors que le formulaire envoie `""` pour le type non retenu : le deuxième prestataire individuel serait refusé (à confirmer).
- c. `setActive(null)` accepté sur une colonne non nulle.
- d. Doublon d'identifiant fiscal non contrôlé avant l'enregistrement.
- **Correctif :** `@Size`, `""` converti en `null`, `active` à `true` par défaut, contrôle explicite du doublon.

#### P5-09 : formulaire de liquidation limité aux 200 premiers prestataires (CWE-840) — Vérifié

- **Emplacement :** `FE/features/execution/components/liquidation/liquidation-saisie/liquidation-saisie.ts:102`, `:189`.
- **Constat :** au-delà de 200, ou si des inactifs occupent la première page, des actifs ne sont pas proposés ; ordre non garanti ; supprimés proposés.
- **Correctif :** `GET /api/prestataires/actifs` (actifs et non supprimés, triés par nom, sous `prestataire:read`), sans filtre côté client.

#### P5-10 : durcissements frontend regroupés — Vérifié, sauf mention

- a. `FE/features/budget/services/exercice.service.ts:31-33` : `delete` vers une route inexistante, sans appelant. À supprimer.
- b. `console.error` de réponses HTTP complètes : `users.ts:136`, `:287`, `:306`, `elaboration.ts:364`, `:390`, `:428`, `nomenclature.ts:95`, `:108`. À retirer.
- c. `FE/features/shared/utils/print-window.ts:7` : `window.open` d'une URL blob sans `noopener` ; échappement du HTML imprimé à confirmer chez chaque appelant.
- d. `FE/features/auth/services/auth.service.ts:73` : suppression d'un ancien jeton de `localStorage`, nettoyage sans risque.

## 3. Points vérifiés sans anomalie

- **Motifs à risque :** aucun `bypassSecurityTrust*`, `eval`, `new Function`, `outerHTML`, `insertAdjacentHTML`. Un seul `[innerHTML]` (`users.html:328`), données passées par `escapeHtml`.
- **Stockage et redirection :** aucun jeton en stockage, aucun `returnUrl`, aucun `target="_blank"`.
- **Routes :** toutes les routes métier ont `authGuard` et `permissionGuard` ; `login` et `auth/verify-2fa` publiques ; `auth/set-password`, `mon-compte` et `dashboard` exigent l'authentification.
- **Sidebar :** filtrée par permission, mêmes valeurs que les routes.
- **`angular.json` :** configuration par défaut `production`, optimisée, sans source maps.
- **Ressources tierces :** aucune URL externe dans `index.html` ni `styles.scss`.
- **Dépendances :** `npm audit --omit=dev` : 0 vulnérabilité. `pom.xml` : Spring Boot 4.1.2, Spring Boot Admin client 4.1.4, JJWT 0.13.0, sans vulnérabilité notable connue (analyse Maven non lancée).
- **Contrôleurs :** `@PreAuthorize` partout, DTO sans entité exposée, référentiel commun sans IDOR de direction ; `SpaIndexController` sans paramètre d'entrée.
- **Écrans IAM :** AUDITOR jamais proposé, rôles inactifs seulement s'ils sont déjà détenus, ADMIN exclu des délégations, email en lecture seule, messages serveur affichés.

## 4. Écarts de documentation à arbitrer (pas des failles)

- `CLAUDE.md` indique Spring Boot 4.0.3, `pom.xml:8` déclare 4.1.2.
- La route `compte/releve` et la sidebar utilisent `dashboard:compte`, absente du backend. À confirmer : chaque détenteur de `dashboard:compte` détient aussi `compte:read`.
- `PrestaireDTO.java:18` renvoie à une règle « miroir » dans `prestataires.ts`, non vérifiée.

## 5. Lots de correctifs

| Lot | Constats | Objet | Prérequis |
|---|---|---|---|
| 1 | P5-05 | Formules neutralisées dans les deux exports CSV | Aucun |
| 2 | P5-06 | Création et modification d'un compte en un seul appel transactionnel | Aucun |
| 3 | P5-03, P5-04, P5-08, P5-09 | Prestataires : suppression, identité après usage, journal, validation, liste des actifs | D2 |
| 4 | P5-01, P5-02, P5-07 | Nomenclature : versions réservées, version active à l'imputation, intégrité de l'arbre, verrou | D1 |
| 5 | P5-10 | Nettoyages frontend | Aucun |

## Décisions requises

- **D1 (P5-01) : qui gère les versions de nomenclature ?** (a) Recommandé : `create`, `duplicate`, `activate` et les écritures sur la version ACTIVE exigent `exercice:display` (OD) ; `nomenclature:write` suffit pour un brouillon ; activation d'une version vide refusée. (b) Statu quo.
- **D2 (P5-03, P5-04) : prestataire déjà utilisé.** (a) Recommandé : suppression refusée (désactivation à la place) et identité figée dès qu'un dossier non brouillon le porte ; coordonnées et état modifiables. (b) Modification libre, avec avant/après au journal seulement.

## 6. À traiter ensuite

Dernière phase. Les points non examinés de la section 7 font l'objet d'un passage ciblé.

## 7. Fichiers lus et limites

**Lus (14, souvent par plages) :** `docs/audit/SUIVI.md`, `docs/audit/PLAN.md`, `docs/audit/phase-4-rapport.md` (l. 1-60), `PrestaireController`, `PrestaireService`, `PrestaireDTO`, `NomenclatureController`, `NomenclatureService`, `NomenclatureVersionService`, `SpaIndexController`, `app.routes.ts`, `audit.ts` (l. 238-301), `reporting.ts` (l. 335-370), `users.ts` (l. 60-79, 240-314).

**Consultés par recherche ciblée :** `phase-2-rapport.md`, `PERMISSIONS.md`, `init.sql`, modèle, mapper et repository des prestataires, `BaseEntity`, DTO, modèle et repositories de nomenclature, `NomenclatureVersionController`, extraits de `LigneBudgetaireService` et `LiquidationService`, `ExerciceBudgetaireController`, `UserCreateDTO`, `pom.xml`, `angular.json`, `index.html`, `styles.scss`, `sidebar.ts`, `users.html`, `permissions.ts`, `escape-html.ts`, `exercice.service.ts`, `user.service.ts`, `liquidation-saisie.ts`.

**Non examiné (budget atteint) :**
- point hérité 5 : masquages d'`elaboration.ts`, `amenagement.ts`, `exercices.ts` ;
- point hérité 6 : modification d'un brouillon par un autre que son créateur (`LiquidationService`, `CompteReserveService`) ;
- `print-window.ts` et ses appelants (P5-10 c) ;
- `prestataires.ts` (P5-08 b) ;
- `nomenclature.ts` (masquages) ;
- reste de `LigneBudgetaireService`, `GlobalExceptionHandler`, `WebConfig`, `permission.guard.ts`, `auth.guard.ts` ;
- analyse Maven des dépendances transitives ; infrastructure et en-têtes servis (hors périmètre).
