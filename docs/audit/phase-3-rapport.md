# Audit de sécurité SIGEFE : phase 3, budget, élaboration D0→D4 et exécution

Date : 2026-11-05. Rapport de l'agent `security-auditor`. Périmètre : `LigneBudgetaireController`, `ExerciceBudgetaireController`, `TrimestreController`, `AmenagementBudgetaireController`, `BudgetExecutionController`, leurs services, DTO, repositories et le graphe de transitions.

`BE/` = `gbufet-backend/src/main/java/com/dgtcp/gbufet_backend`.

**Statuts :**
- **Vérifié** : constaté à la lecture du code, non rejoué à l'exécution.
- **À confirmer** : dépend d'un comportement d'exécution ou d'un fichier non lu.

## 1. Synthèse

| Gravité | Nombre | Constats |
|---|---:|---|
| Critique | 0 | |
| Élevée | 5 | P3-01 à P3-05 |
| Moyenne | 4 | P3-06 à P3-09 |
| Faible | 1 (regroupé) | P3-10 |

Trois défauts dominent :
1. Des routes directes permettent de déplacer des crédits adoptés sans passer par l'approbation de l'OD. Le frontend ne les appelle pas.
2. Quatre rôles peuvent clore un exercice, alors que seul l'OD a l'écran correspondant.
3. La clôture d'un trimestre déplace des crédits sans verrou et peut les verser sur une ligne non adoptée.

Le contrôle par direction (IDOR) et le graphe D0→D4 sont sains sur le fond. Les faiblesses portent sur les verrous, l'acteur de D1→D2 et le traitement de son propre dossier.

**Points hérités des phases précédentes :**

| # | Point | Réponse | Constat |
|---|---|---|---|
| 1 | `updateExercice` clôt sans fermer les trimestres ni reporter le solde | Confirmé. Le report est impossible à cet endroit : il exige un exercice suivant | P3-02, D1 |
| 2 | Calculs de `montantExecute` hors liquidations | Seul `LiquidationService.java:331` l'écrit explicitement, sous verrou et en calcul exact. Hors liquidations, il est lu sans calcul exact, et la clôture de trimestre peut l'écraser avec une valeur périmée | P3-03, P3-08 |
| 3 | Motif de rejet dans l'URL | Confirmé, côté serveur et côté Angular | P3-08 a |
| 4 | Une ligne peut-elle quitter D4A avec un dossier en cours ? | Non, sauf course étroite. D4A n'a aucune transition sortante, `update` et `delete` le refusent. Seule exception : D3A→D4A et D3A→D4B concurrents, sans verrou | P3-04 |
| 5 | Changement direct du statut d'un exercice | Confirmé, y compris CLOS→OUVERT | P3-02 |

## 2. Constats

### Élevée

#### P3-01 : routes directes qui contournent l'approbation de l'OD (OWASP A01, CWE-285, CWE-841) — Vérifié

- **Emplacement :** `BE/budget/controller/BudgetExecutionController.java:25-80` ; `BE/budget/service/BudgetExecutionService.java:29-51`, `:52-98`, `:105-168`.
- **Constat :**
  - Le circuit normal est `POST /api/amenagements`, puis statut `EN_ATTENTE_OD`, puis approbation par `budget:validate`.
  - `POST /api/budget-execution/virement-credit` (`virement:write`) et `/virement-intra-ligne` (`reaffectation:write`) exécutent le mouvement immédiatement.
  - Ces deux routes ne contrôlent pas que les lignes appartiennent au même exercice. Ce contrôle n'existe que dans `AmenagementBudgetaireService.java:150-153`.
  - `/transfert-credit` (`transfert:write`) remplace les trimestres d'une ligne sans contrôler son statut (ligne D4A ou rejetée comprise), le trimestre cible (clôturé, autre année), ni l'exercice, et sans verrou.
  - `/historique-amenagements` lit le journal d'audit sans `audit:read` : les 100 dernières entrées `BUDGET_LINE`, filtrées ensuite.
  - Aucun appelant trouvé dans `gbufet-app/src/app` ni dans `src/test` (recherche par suffixe d'URL). Même chose pour `PATCH /api/lignes-budgetaires/{id}/transfer`.
- **Scénario :** un CDFM appelle `virement-credit` avec deux lignes D4A et déplace des crédits adoptés sans aucune décision de l'OD, y compris entre deux exercices.
- **Correctif :** supprimer les quatre routes de `BudgetExecutionController` et la méthode `transfertCredit`. Garder `virementCredit` et `virementIntraLigne` comme méthodes internes appelées par `approuver`. Vérifier avant suppression le `PATCH /transfer` (constat P3-10 e).

#### P3-02 : clôture et réouverture d'exercice hors circuit, par des rôles trop larges (OWASP A01, CWE-285, CWE-840) — Vérifié

- **Emplacement :** `BE/budget/service/ExerciceBudgetaireService.java:45-59`, `:83-90`, `:113-143` ; `BE/budget/controller/ExerciceBudgetaireController.java:32-42` ; `docs/PERMISSIONS.md:86-88` ; `gbufet-app/src/app/app.routes.ts:21`.
- **Constat :**
  - a. `updateExercice` applique `dto.statut` tel quel (`:126-128`). Une clôture ne ferme donc pas les trimestres, ne reporte pas le solde et ne fixe pas forcément `dateCloture`.
  - b. CLOS→OUVERT est accepté, ce qui lève tous les contrôles `assertOuvert` des liquidations et du compte.
  - c. Deux exercices `OUVERT` deviennent possibles. `findByStatut` (`:51`) échoue alors à chaque création d'exercice.
  - d. `POST /api/exercices` clôt l'exercice ouvert et ses trimestres, et reporte le solde. Il suffit de `exercice:write`, détenu par ADAM, CDFM, OD et OP, alors que l'écran n'est ouvert qu'à l'OD (`exercice:display`).
  - e. L'année du nouvel exercice n'est pas comparée à celle de l'ancien : le solde peut être reporté vers une année antérieure.
  - f. `annee` reste modifiable (`:123`), y compris sur un exercice clos, alors que les trimestres sont rattachés par année : ils deviennent orphelins. Aucun contrôle n'empêche non plus un exercice d'être sa propre référence (`:132-135`).
  - g. Le journal écrit seulement « Mise à jour de l'exercice » (`:141`) : une clôture ou une réouverture n'y est pas identifiable.
- **Scénario :** un Agent DAM envoie `POST /api/exercices` avec l'année suivante : l'exercice en cours est clos et tous les dossiers en cours sont bloqués.
- **Correctif :**
  - Retirer `statut` et `dateCloture` de `updateExercice`, et refuser tout statut différent de l'actuel. D'après le commentaire de `:125`, le formulaire n'envoie pas le statut (à confirmer dans `exercices.ts`, non lu).
  - Rassembler la clôture en une seule méthode : verrou sur l'ancien exercice, année nouvelle strictement supérieure, trimestres fermés, report.
  - Refuser le changement d'année dès que des trimestres existent, et l'auto-référence.
  - Journaliser les valeurs avant et après.
  - Permission : voir D2. Mode de clôture : voir D1.

#### P3-03 : report de clôture de trimestre sans verrou, vers une destination non contrôlée (CWE-362, CWE-667, CWE-841) — Vérifié

- **Emplacement :** `BE/budget/service/TrimestreService.java:71-100`, `:102-173` ; `BE/budget/repository/LigneBudgetaireRepository.java:27` ; `BE/liquidation/service/LiquidationService.java:318-323`.
- **Constat :**
  - a. Ni le trimestre ni les lignes ne sont verrouillés, et aucune entité n'a `@Version`. Deux clôtures simultanées passent le contrôle de statut : quand aucune ligne de destination n'existe, chacune crée sa ligne D4A avec le reliquat, et le crédit est dupliqué.
  - b. Aucune entité n'a `@DynamicUpdate` non plus : Hibernate réécrit par défaut toutes les colonnes. Une approbation C4A concurrente, même verrouillée, peut voir `montantExecute` écrasé par la valeur lue avant elle. Le disponible est alors surévalué alors que le compte a bien été débité.
  - c. `findForReport` ne filtre pas le statut de la destination. `matches.get(0)` (`:147`) peut être une ligne D0, D1, D2, D3A ou rejetée (D3B, D4B). Le crédit adopté quitte alors le total D4A. Sur une ligne D0 ou D1, il disparaît au prochain `update`, qui recalcule quantité × prix.
  - d. Le statut du trimestre suivant n'est pas contrôlé. Comme l'ordre d'ouverture est libre, ouvrir T1 après avoir clos T2 reporte le reliquat de T1 vers un trimestre clos, où plus aucune liquidation n'est possible.
  - e. Le reliquat ne tient pas compte des dossiers en cours (C1, C2, C3A). Après report, la ligne a un disponible nul et l'approbation est refusée (`LiquidationService.java:320-323`). Cela vide de sa portée la décision de phase 2 : « l'ouverture du trimestre n'est pas revérifiée à l'approbation ». Voir D5.
  - f. Calculs non exacts : `:127`, `:149`.
- **Scénario :** une double validation de la clôture crée deux lignes de report identiques, et le total annuel adopté augmente sans aucune décision.
- **Correctif :**
  - Verrouiller le trimestre avec `RowLocker` et revérifier son statut après verrou.
  - Verrouiller source et destination avant tout calcul, puis utiliser `CalculMontants`.
  - Filtrer la destination sur `D4A`, sinon créer une nouvelle ligne.
  - Refuser le report vers un trimestre clos.
  - Inscrire au journal, pour chaque ligne, le montant, la source et la destination.

#### P3-04 : aucune transition, modification ou suppression de ligne n'est verrouillée (CWE-362, CWE-367) — Vérifié

- **Emplacement :** `BE/budget/service/LigneBudgetaireService.java:154-166`, `:182-205`, `:214-246`, `:249-269`, `:305-354`. `RowLocker` n'est pas utilisé dans ce service, alors que `LiquidationService.java:223`, `:257`, `:273` l'utilise.
- **Constat :** le statut est contrôlé puis écrit sans verrou. Trois conséquences :
  - `update` concurrent de D1→D2 : le montant change après la soumission, et le statut peut être réécrit à D1 (écriture de toutes les colonnes).
  - `delete` concurrent de D1→D2 : une ligne soumise disparaît.
  - D3A→D4A et D3A→D4B concurrents : le dernier écrit l'emporte. Une ligne peut finir rejetée alors qu'une liquidation a été créée pendant la fenêtre où elle était D4A. `LiquidationService` ne revérifie pas D4A après la création.
- **Scénario :** pendant que le CDFM soumet une ligne à l'OD, une modification en cours d'envoi change son montant et la ramène à D1, sans message d'erreur.
- **Correctif :**
  - `rowLocker.lock(...)` en tête de `changerStatut`, `changerStatutDansLot`, `update`, `delete` et `transferer`, avant les contrôles de statut.
  - Traiter les lots dans un ordre stable (identifiants triés) pour limiter les interblocages.
  - Par sécurité, revérifier `D4A` dans `imputerEtDebiter`, après le verrou de `LiquidationService.java:318` : une ligne de code.

#### P3-05 : le budget n'applique pas l'interdiction de traiter son propre dossier (OWASP A04, CWE-284) — Vérifié

- **Emplacement :** `BE/budget/service/LigneBudgetaireService.java:182-205`, `:214-246` ; `BE/budget/service/AmenagementBudgetaireService.java:94-117`, `:119-130` ; `BE/budget/controller/LigneBudgetaireController.java:39-73` ; `docs/PERMISSIONS.md:73`, `:90`, `:75`, `:108` ; `gbufet-app/.../amenagement.ts:73`.
- **Constat :**
  - `PropreDossierAuditor` existe et s'applique aux liquidations (`LiquidationService.java:283-285`), mais ni aux lignes ni aux aménagements.
  - **Aménagement :** l'OD détient `virement:write` et `budget:validate`. Il peut soumettre puis approuver son propre aménagement. Seul Angular masque la soumission (`canSoumettre`).
  - **Ligne :** les écritures exigent `ligne:write` (détenu aussi par OD et OP), et non `budget:create`, que le backend n'utilise nulle part alors qu'Angular s'en sert (`elaboration.ts:196`). L'OD peut donc créer une ligne D0 que le CDFM soumet, puis la valider. Il peut aussi modifier une ligne D1 créée par quelqu'un d'autre : `createdBy` ne le détecterait pas.
- **Scénario :** un OD crée un aménagement de 50 millions de FCFA avec les routes de l'API, puis l'approuve lui-même.
- **Correctif :** voir D3.
  - Appliquer `PropreDossierAuditor` aux transitions de validation et d'adoption, et à `AmenagementBudgetaireService.approuver`, avec un test sur le statut après verrou.
  - Exiger `budget:create` sur `POST`, `PUT`, `DELETE`, `/bulk` et `/transfer` des lignes.

### Moyenne

#### P3-06 : D1→D2 accessible à l'agent de direction, qui peut aussi réécrire une ligne déjà saisie (CWE-841, CWE-285) — Vérifié

- **Emplacement :** `BE/budget/service/LigneBudgetaireService.java:63-64`, `:80`, `:158` ; `docs/PERMISSIONS.md:74` ; `docs/WORKFLOWS.md:48-49`.
- **Constat :**
  - D0→D1 et D1→D2 exigent la même permission, `budget:submit`, détenue par USER_DIRECTION et CDFM.
  - Le commentaire de `:74-76` confie le chiffrage à la DAM, et `docs/WORKFLOWS.md` attribue D1→D2 au CDFM.
  - USER_DIRECTION peut pourtant fixer quantité et prix, passer D0→D1→D2 seul, et ainsi saisir l'OD sans contrôle de la DAM.
  - USER_DIRECTION peut aussi modifier ou supprimer, pour sa direction, une ligne D1, y compris une ligne créée ou chiffrée par ADAM ou CDFM.
- **Scénario :** un agent de direction chiffre lui-même sa ligne et la soumet directement à l'OD, en sautant le CDFM.
- **Correctif :** voir D4. `.allow("D1", "D2", "budget:submit", "scope:all-directions")` ne demande aucune nouvelle permission. Réserver l'écriture sur D1 aux comptes à périmètre global.

#### P3-07 : exercice clos, trimestre clos et saisie fermée non contrôlés hors liquidations (CWE-840) — Vérifié

- **Emplacement :** `BE/budget/service/LigneBudgetaireService.java:88-151`, `:154`, `:214`, `:182`, `:249`, `:305-354` ; `BE/budget/service/AmenagementBudgetaireService.java:42`, `:94` ; `BE/budget/service/TrimestreService.java:47-69`, `:71-100` ; `BE/budget/service/ExerciceBudgetaireService.java:83-90`, `:102-111`.
- **Constat :** `ExerciceControle.assertOuvert` n'est appelé ni dans le paquet `budget` ni par les aménagements.
  - a. Création, modification, suppression et transition de ligne sont possibles sur un exercice clos. `update` peut aussi rattacher une ligne à un exercice clos.
  - b. Un aménagement peut être créé et approuvé sur un exercice clos. Un aménagement en attente reste approuvable après la clôture.
  - c. `cloturerTrimestres` ne ferme que les trimestres `OUVERT`. Les `INACTIF` le restent, et `ouvrir` puis `cloturer` y restent possibles : le report modifie alors les montants d'un exercice clos.
  - d. `ouvrir` contrôle par `existsByAnneeAndStatut` (`:57`), sans verrou : deux trimestres peuvent s'ouvrir en même temps.
  - e. Saisie fermée : seul `create` la contrôle (`:113`). `update`, `transferer` et D0→D1 restent possibles pour les comptes non exemptés.
  - f. Les trimestres d'une ligne ne sont contrôlés ni sur l'année ni sur la clôture (`:135-142`, `:334-341`, `:255`). Une ligne peut porter un trimestre clos ou d'un autre exercice, ou aucun trimestre (à confirmer si c'est voulu). Il s'agit du rattachement à un objet trimestre, et non d'une date : cela ne contredit pas la décision sur le calendrier.
  - g. Une réaffectation peut créditer une ligne d'un trimestre clos : `AmenagementRegles.verifierReaffectation` ne regarde pas le statut.
- **Scénario :** après la clôture, un OD approuve un virement resté en attente et modifie le budget d'un exercice déjà clos.
- **Correctif :**
  - `assertOuvert` sur toutes les écritures et avancements, en laissant les rejets permis comme aux liquidations (`LiquidationService.java:286-289`).
  - `cloturerTrimestres` ferme aussi les trimestres inactifs.
  - Verrou sur l'exercice dans `ouvrir`.
  - Contrôle commun des trimestres (année de l'exercice, non clôturé).
  - Contrôle de saisie fermée partagé par `create`, `update`, `transferer` et D0→D1.

#### P3-08 : saisies non bornées, motif dans l'URL, calculs non exacts (OWASP A04, CWE-598, CWE-20, CWE-190) — Vérifié, sauf (c) et (f) à confirmer

- **Emplacement :** voir chaque point.
- **Constat :**
  - a. **Motif dans l'URL (point hérité 3) :** `LigneBudgetaireController.java:47-50` et `gbufet-app/.../ligne-budgetaire.service.ts:33-34`. Le motif se retrouve dans les journaux d'accès du serveur et du proxy, et dans l'historique du navigateur.
  - b. **Motif sans limite :** `Limites.assertMotifValide` (500 caractères) n'est appelé ni pour les lignes (`LigneBudgetaireService.java:214`) ni pour les aménagements (`AmenagementBudgetaireService.java:119`). Le motif est aussi écrit dans le journal (`LigneBudgetaireService.java:242-243`).
  - c. **Validation des lots :** `createBulk` et `bulkChangerStatut` n'appellent pas `Limites.assertLotValide` (`LigneBudgetaireController.java:33-37`, `:62-67`). `List<@Valid LigneBudgetaireDTO>` sans `@Validated` (absent de tout le code) ne déclenche peut-être pas la validation : à confirmer à l'exécution.
  - d. **Autres saisies :** `AmenagementBudgetaireController.java:25` n'a pas `@Valid` et `AmenagementBudgetaireDTO` n'a aucune contrainte relevée. `nomActivite` n'a pas de maximum (colonne de 255). `libelle` d'exercice n'a pas de maximum (colonne de 100). Un dépassement aboutit à une erreur de base plutôt qu'à un message clair.
  - e. **Calculs non exacts :** `BudgetExecutionService.java:72`, `:78-79`, `:128`, `:135-136` ; `TrimestreService.java:127`, `:149` ; `AmenagementBudgetaireService.java:169` ; `LigneBudgetaireMapper.java:51`. `CalculMontants` existe mais le paquet `budget` ne l'utilise pas. Sans plafond de montant, un dépassement de capacité peut produire un solde négatif.
  - f. **Erreurs de conversion :** `longValueExact` (`LigneBudgetaireService.java:371`) lève une `ArithmeticException` que rien ne traite spécifiquement. Une quantité infinie lèverait une `NumberFormatException` à `:368`. Réponse probable : 500. À confirmer dans `GlobalExceptionHandler`, non lu.
- **Scénario :** un motif de rejet contenant des informations sur un prestataire ou une direction reste en clair dans les journaux nginx.
- **Correctif :**
  - `PATCH /{id}/statut` avec un corps JSON `{statut, motif}`, comme pour le rejet des aménagements, avec la mise à jour d'Angular.
  - `assertMotifValide` partout. `assertLotValide` sur les deux lots.
  - Validation explicite de chaque élément du lot.
  - `@Valid` et bornes sur les DTO.
  - `CalculMontants` partout. Un calcul de montant commun qui transforme ces erreurs en `BusinessException`.

#### P3-09 : piste d'audit incomplète sur les opérations budgétaires (OWASP A09, CWE-778) — Vérifié

- **Emplacement :** `BE/budget/service/AmenagementBudgetaireService.java:42-71`, `:94-130` ; `BE/budget/service/LigneBudgetaireService.java:163-165`, `:350-352` ; `BE/budget/service/TrimestreService.java:94-97`.
- **Constat :**
  - Ce service n'a pas `AuditService` : ni la soumission ni le rejet d'un aménagement ne sont journalisés. Un rejet ne garde son motif que sur l'entité, et l'auteur de la décision n'est pas inscrit au journal.
  - L'approbation n'apparaît qu'à travers le virement, sans identifiant de l'aménagement.
  - `update` et `delete` d'une ligne n'indiquent ni l'ancien ni le nouveau montant, alors que `LiquidationService.java:250-251` le fait.
  - La clôture de trimestre n'indique qu'un nombre de lignes, sans montants.
- **Scénario :** après un rejet contesté, le journal ne permet pas de savoir qui a rejeté l'aménagement ni avec quel motif.
- **Correctif :** journaliser création, approbation et rejet des aménagements avec identifiant, type, montant et motif borné. Ajouter les montants avant et après sur les lignes, et le détail par ligne à la clôture (voir P3-03).

### Faible

#### P3-10 : durcissements regroupés — Vérifié, sauf mention

- a. `TrimestreService.java:86-88` renvoie `e.getMessage()` de toute exception au client (CWE-209). Renvoyer un message générique et garder le détail au journal technique.
- b. `LigneBudgetaireService.java:237-239` enregistre comme motif de rejet un motif transmis sur une transition qui n'est pas un rejet. Ne l'écrire que pour D3B et D4B.
- c. `LigneBudgetaireRepository.java:56-60` : les sommes incluent les D0 de toutes les directions si l'appelant demande `statusCodes=D0`, alors que `VISIBLES` (`:39-41`) les réserve à leur direction. Exclure les D0 hors de la direction de l'utilisateur.
- d. `LigneBudgetaireService.java:158` refuse la suppression d'un brouillon D0, alors que D1 est supprimable et que le message parle de brouillon. Vraisemblablement une anomalie : à confirmer.
- e. `LigneBudgetaireService.java:249-269` (`PATCH /transfer`) : aucun appelant Angular trouvé. Le supprimer plutôt que de le durcir.
- f. `BudgetExecutionService.java:139-144` : `nouvelleQuantiteSource` et `nouvelleQuantiteCible` sont libres et ignorées si invalides. Après un virement, quantité × prix ne correspond plus à `montantPrevisionnel`. Sans effet sur les contrôles, puisque D4A n'est plus recalculée, mais les états peuvent afficher des chiffres incohérents. Refuser les valeurs invalides au lieu de les ignorer.
- g. `ExerciceBudgetaireController.java:46-47` : un corps sans `ouvert` ferme la saisie. Exiger la valeur.
- h. `LigneBudgetaireRepository.java:27` compare `nomActivite` à l'identique, alors qu'`AmenagementRegles` normalise. Une simple différence de casse crée une ligne de report distincte.

## 3. Points vérifiés sans anomalie

| Point | Résultat | Références |
|---|---|---|
| Permissions par endpoint | Toutes les routes ont `@PreAuthorize`. Écarts seulement sur `exercice:write` (P3-02) et `ligne:write` / `budget:create` (P3-05) | Les cinq contrôleurs |
| Direction (IDOR), lignes | `assertCanAccess` sur toutes les écritures et `update` contrôle ancienne et nouvelle direction ; filtre imposé par le serveur en lecture | `LigneBudgetaireService.java:96`, `:157`, `:185`, `:217`, `:252`, `:298`, `:318-319` ; `DirectionScope.java:39-50` |
| Direction (IDOR), aménagements | `getAll` et `rejeter` ne filtrent pas, mais tous les détenteurs (CDFM, OD) sont globaux : non exploitable aujourd'hui | `docs/PERMISSIONS.md:75`, `:104`, `:108` |
| Graphe D0→D4 | Étape sautée et retour arrière refusés ; D3B, D4A et D4B sont terminaux ; acteur vérifié en plus du graphe | `LigneBudgetaireService.java:62-72` ; `WorkflowTransitions.java:42-53` |
| Délégation OP→OD | D3A→D4x exige `budget:adopt`, D2→D4x exige `validate` + `adopt` : un OD seul est refusé | `LigneBudgetaireService.java:67-70` |
| Rejet tracé | Motif obligatoire sur D3B et D4B ; rejet en lot sans motif refusé ; motif sur l'entité et au journal | `WorkflowTransitions.java:50-52` ; `LigneBudgetaireService.java:193`, `:237-245` |
| Élément validé figé | Après D1, `update` et `transferer` sont refusés ; `delete` n'accepte que D1 ; le statut n'est jamais modifiable par le DTO | `LigneBudgetaireService.java:80`, `:158`, `:253`, `:323`, `:344` |
| Mass assignment | `toEntity` ne copie ni statut, ni exécuté, ni identifiant ; le montant client est écrasé par le calcul serveur | `LigneBudgetaireMapper.java:56-66` ; `LigneBudgetaireService.java:144`, `:347` |
| `montantInitial` | Figé une seule fois à l'adoption, sur les deux chemins | `LigneBudgetaireService.java:197-199`, `:234-236` ; `LigneBudgetaire.java:75-77` |
| Calcul du montant de ligne | Décimal exact, arrondi, dépassement détecté (voir P3-08 f pour le type d'erreur) | `LigneBudgetaireService.java:362-372` |
| Verrous des aménagements | Aménagement verrouillé à l'approbation et au rejet ; lignes verrouillées par identifiant croissant ; disponible relu après verrou grâce à `refresh` | `AmenagementBudgetaireService.java:95`, `:123` ; `BudgetExecutionService.java:171-175` ; `RowLocker.java:25` |
| Injection | Toutes les `@Query` lues sont paramétrées ; aucune requête native dans le repository des lignes | `LigneBudgetaireRepository.java` |
| Report du solde | Verrouillé et protégé contre un second report | `ReportSoldeService.java:41`, `:49-50` (recherche ciblée, fichier non lu en entier) |

## 4. Écarts de documentation à arbitrer (pas des failles)

- `docs/WORKFLOWS.md:48` attribue D0→D1 au CDFM, alors que `docs/PERMISSIONS.md:74` donne aussi `budget:submit` à USER_DIRECTION et qu'ADAM crée directement en D1. À aligner après D4.
- `docs/WORKFLOWS.md:22` indique `budget:create`, alors que le backend exige `ligne:write` (P3-05).
- `exercice:write` et `exercice:display` ont des descriptions qui se recouvrent (`docs/PERMISSIONS.md:32-34`). À clarifier après D2.

## 5. Lots de correctifs

| Lot | Constats | Contenu | Prérequis |
|---|---|---|---|
| 1 | P3-01, P3-10 e | Suppression des routes directes et de `/transfer` | Aucun |
| 2 | P3-02 | Statut retiré de `updateExercice`, clôture unique, contrôles d'année, journal | D1, D2 |
| 3 | P3-04 | Verrous sur les lignes, revérification D4A à l'imputation | Aucun |
| 4 | P3-03, P3-10 a, h | Clôture de trimestre verrouillée, destination contrôlée, calculs exacts | D5 ; après le lot 3 pour un même schéma de verrou |
| 5 | P3-05 | Propre dossier sur budget et aménagements, `budget:create` sur les écritures | D3 |
| 6 | P3-06 | Acteur de D1→D2, écriture sur D1 | D4 |
| 7 | P3-07 | Exercice clos, trimestres, saisie fermée | Lot 2 pour la clôture des trimestres inactifs |
| 8 | P3-08, P3-09, P3-10 b, c, d, f, g | Motif en corps de requête, bornes, `CalculMontants`, journal | Lot 1 (moins de code à reprendre) |

Ordre conseillé : 1, 3, 2, 4, 5, 6, 7, 8.

Après le lot 1, `transfert:write` et `reaffectation:write` ne protègent plus aucune route. Elles restent inscrites dans `init.sql`, sans effet. À retirer quand la matrice sera revue.

## Décisions requises

**D1. Comment clore un exercice (points hérités 1 et 5).**
- `ReportSoldeService.reporter(ancien, nouveau)` exige un exercice suivant.
- **Recommandation :** la clôture passe uniquement par la création de l'exercice suivant. Elle est définitive : ni statut dans `updateExercice`, ni réouverture.
- Autre option : une route de clôture explicite, avec un report différé à la création de l'année suivante. Cela demande de gérer un état « clos, solde non reporté » : plus de code, et la règle de report devient moins directe.

**D2. Qui peut créer un exercice et donc clore le précédent.**
- **Recommandation :** l'OD seul, en exigeant `exercice:display` sur `POST` et `PUT` (la permission décrite « Ouvrir et fermer les exercices »). Cela ne touche pas à `init.sql` et correspond à l'écran actuel.
- À vérifier au correctif : aucun autre écran d'ADAM, CDFM ou OP n'appelle ces routes (`exercice.service.ts` et ses appelants non lus).

**D3. Propre dossier sur le budget.**
- **Recommandation :** appliquer l'interdiction à la validation et à l'adoption des lignes (D2→D3x, D3A→D4x, D2→D4x) et à l'approbation et au rejet des aménagements, comme aux liquidations.
- La soumission reste permise au créateur (D0→D1, D1→D2), car elle fait partie du circuit normal du CDFM.
- Associer à `budget:create` sur les écritures, sans quoi une modification par l'OD d'une ligne créée par un autre échappe au contrôle.

**D4. Rôle d'USER_DIRECTION après D0.**
- **Recommandation :** il passe D0→D1 et ne peut plus ni modifier ni supprimer après D1. D1→D2 est réservé au CDFM (`budget:submit` + `scope:all-directions`).
- Si les directions doivent pouvoir corriger une ligne D1, garder cette écriture mais imposer quand même D1→D2 au CDFM.

**D5. Dossiers en cours à la clôture d'un trimestre.**
- La décision de phase 2 laisse ces dossiers aller au bout, mais le report retire leur crédit (P3-03 e).
- **Recommandation :** le reliquat exclut le montant des dossiers C1, C2 et C3A de la ligne, afin qu'ils restent approuvables.
- Autre option : refuser la clôture tant que des dossiers sont en cours, ce qui est plus simple mais peut bloquer la clôture.
- Autre point lié : si le trimestre suivant est déjà clos, refuser la clôture (recommandé) plutôt que de chercher un trimestre plus loin.

**D6. Retirée après relecture de la règle métier.** L'auditeur avait reçu un résumé incomplet de la règle du virement et signalé un écart avec `AmenagementRegles.java:29-33`, `:44-48`. La règle donnée par l'utilisateur le 2026-10-23 autorise le virement entre activités différentes d'un même compte et d'une même direction, et le refuse seulement au sein d'une même ligne (même compte, même direction, même activité). Le code est conforme : aucun correctif.

## 6. À traiter dans une phase ultérieure

- **Phase 4 :** `exercice:write`, `ligne:write`, `transfert:write` et `reaffectation:write` dans la matrice. La règle de non-cumul approuvée en phase 2 ne couvre pas `budget:create` avec `budget:validate`, ni `virement:write` avec `budget:validate` : à étudier avec D3, car l'OD détient aujourd'hui cette dernière paire.
- **Phase 5 :** `elaboration.ts`, `amenagement.ts` et `exercices.ts`, pour les masquages qui doublent les contrôles serveur demandés ici.

## 7. Fichiers lus et limites

**Lus (20, budget atteint) :**
- `docs/audit/SUIVI.md`, `docs/audit/PLAN.md` (plage).
- Les 5 contrôleurs du périmètre.
- `LigneBudgetaireService`, `ExerciceBudgetaireService`, `AmenagementBudgetaireService`, `AmenagementRegles`, `TrimestreService`, `BudgetExecutionService`, `ExerciceControle`.
- `WorkflowTransitions`, `DirectionScope`, `LigneBudgetaireRepository`, `LigneBudgetaireDTO`.
- `LigneBudgetaireMapper` (plage), `LiquidationService.java:150-349` (plage).

**Consultés seulement par recherche ciblée :**
- `docs/PERMISSIONS.md`, `docs/WORKFLOWS.md`, `docs/audit/phase-2-rapport.md` (structure).
- `RowLocker`, `ReportSoldeService`, `Limites`.
- `LigneBudgetaire`, `AmenagementBudgetaire`, `ExerciceBudgetaire`, `AmenagementBudgetaireDTO`, `ExerciceBudgetaireDTO`.
- `app.routes.ts`, `sidebar.ts`, `elaboration.ts`, `amenagement.ts`, `ligne-budgetaire.service.ts`.

**Non examinés :**
- `TransitionAuditor`, `PropreDossier` et `PropreDossierAuditor` (signature et usage seulement).
- `GlobalExceptionHandler` (types de réponse d'erreur, P3-08 f).
- `TraitementParLot` (seulement ce qu'en montre la recherche).
- `AmenagementBudgetaireRepository`, `ExerciceBudgetaireRepository`, `TrimestreRepository`, `BudgetStatusRepository` : non lus, leurs requêtes éventuelles n'ont donc pas été contrôlées.
- `ExerciceBudgetaireMapper`, `AmenagementBudgetaireMapper`, `TrimestreMapper`.
- `CompteReserveService` et le corps complet de `ReportSoldeService`.
- `LiquidationService` en dehors de la plage lue.
- Le frontend, sauf recherches sur les appelants d'URL et les permissions.
- `docs/Comptes.md`.

**Limites :**
- Aucun constat n'a été rejoué : pas d'exécution, pas de base. Les scénarios de concurrence (P3-03, P3-04) sont déduits du code.
- La réécriture de toutes les colonnes repose sur le comportement par défaut d'Hibernate et sur l'absence de `@DynamicUpdate` et de `@Version` dans tout le paquet applicatif.
