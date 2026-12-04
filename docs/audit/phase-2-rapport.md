# Audit de sécurité SIGEFE : phase 2, liquidations et compte de réserve

Date : 2026-11-02. Rapport de l'agent `security-auditor`. Audit par lecture du code, sans test dynamique ni accès à une base.

Notation : `BE` = `gbufet-backend/src/main/java/com/dgtcp/gbufet_backend`.

**Statuts :**
- **Vérifié** : scénario suivi dans le code jusqu'à son effet, sans rejeu.
- **À confirmer** : un point dépend d'une décision ou d'un élément non examiné.

## 1. Synthèse

Le cœur du circuit est solide : graphe de transitions côté serveur, verrous sur l'approbation et sur la validation, pas de double débit, pas d'injection, pas de mass assignment, délégation OP→OD correctement appliquée. Aucun constat critique.

Les faiblesses se situent autour de ce noyau :
- numérotation des références ;
- exercice clos non contrôlé ;
- aucune règle contre l'approbation de son propre dossier ;
- refus non journalisés.

| Sévérité | Nombre | Identifiants |
|---|---|---|
| Critique | 0 | |
| Élevée | 3 | P2-01, P2-02, P2-03 |
| Moyenne | 6 | P2-04 à P2-09 |
| Faible | 1 (regroupé) | P2-10 |

## 2. Constats

### Élevée

#### P2-01 : référence calculée par comptage, création bloquée et référence réutilisable après une suppression (CWE-362, CWE-340) — Vérifié

- **Emplacement :** `BE/liquidation/service/LiquidationService.java:101-104`, `:231` ; `BE/liquidation/model/Liquidation.java:23` ; `BE/shared/exception/GlobalExceptionHandler.java:234`.
- **Constat :**
  - La référence vaut `count + 1` sur l'exercice, sans verrou.
  - Un brouillon C1 est supprimé physiquement, donc le comptage redescend.
  - La colonne est `unique`.
  - Aucun gestionnaire ne traite `DataIntegrityViolationException` : l'erreur tombe dans le gestionnaire générique (500).
- **Scénario :**
  - Blocage : l'exercice compte `LQ-2026-0001`, `0002` et `0003`, et un CDFM supprime le brouillon `0002`, un geste normal. Le comptage vaut 2, la référence suivante est donc `0003`, déjà prise. Toute création échoue en 500 pour toutes les directions, tant qu'un autre brouillon n'est pas supprimé. Si `0003` a quitté C1, cette issue n'existe pas et le blocage peut devenir durable.
  - Réutilisation : supprimer le dernier brouillon puis créer un dossier redonne la même référence à un autre dossier. Le journal d'audit identifie le dossier par `publicId`, mais la référence affichée n'est plus univoque.
  - Concurrence : deux créations simultanées lisent le même comptage, et l'une échoue.
- **Test en dev :** créer 3 liquidations, supprimer la deuxième, en créer une nouvelle. Résultat attendu aujourd'hui : 500.
- **Réserve :** la contrainte vient de `@Column(unique = true)` et de `ddl-auto: update` ; `init.sql` ne la cite pas. Si elle était absente d'une base, on aurait des doublons au lieu d'un blocage.
- **Correctif :**
  - Prendre le numéro dans un compteur jamais décrémenté : séquence par exercice ou colonne sur l'exercice incrémentée sous verrou.
  - Initialiser ce compteur au plus grand numéro existant.
  - Traduire une violation résiduelle en 409 explicite.

#### P2-02 : opérations et approbations possibles sur un exercice clos (CWE-840, OWASP A04) — Vérifié

- **Emplacement :** `BE/compte/service/CompteReserveService.java:66-69`, `:172-200`, `:364-377` ; `BE/liquidation/service/LiquidationService.java:84-86`, `:179-188`, `:250-280` ; `BE/budget/service/ExerciceBudgetaireService.java:48-51`.
- **Constat :**
  - Le statut `ExerciceStatus` n'est utilisé que dans `ExerciceBudgetaireService`. Ni `LiquidationService` ni `CompteReserveService` ne le contrôlent.
  - La clôture ne touche pas aux trimestres : un trimestre laissé `OUVERT` le reste.
- **Scénario :**
  - Compte : l'exercice 2025 est clos par la création de 2026. Un CDCF appelle `POST /api/compte-reserve/{id2025}/operations` puis `/operations/submit`, le TGE valide, et le solde 2025 change.
  - Liquidation : un dossier resté en C3A à la clôture est approuvé. `montantExecute` de la ligne 2025 augmente et le compte 2025 est débité.
  - Création : une nouvelle liquidation sur une ligne D4A de 2025 est acceptée si le trimestre 2025 est resté ouvert.
- **Correctif :**
  - Ajouter un contrôle unique « exercice ouvert » à la création et à la modification d'une liquidation, à la transition vers C4A, ainsi qu'aux opérations manuelles du compte (création, modification, soumission, validation).
  - Fermer les trimestres de l'exercice à sa clôture.
- **Décision requise :** les dossiers en cours à la clôture doivent-ils être refusés, ou une période complémentaire est-elle prévue ?

#### P2-03 : aucune règle contre le traitement de son propre dossier (CWE-284, séparation des tâches) — Vérifié pour le code, cumul de rôles à confirmer en phase 4

- **Emplacement :** `BE/liquidation/service/LiquidationService.java:65-76`, `:236-245` ; `BE/shared/workflow/WorkflowTransitions.java:42-53` ; `BE/compte/service/CompteReserveService.java:172-179` ; `BE/shared/model/BaseEntity.java:36-41`.
- **Constat :**
  - Le contrôle ne porte que sur les permissions. `createdBy` existe et est alimenté, mais aucune classe de `liquidation`, `compte` ou `shared` ne le lit.
  - La recherche dans le paquet `iam` ne trouve aucune règle d'incompatibilité entre rôles métier : les noms de rôles n'y apparaissent que dans l'énumération. `docs/PERMISSIONS.md:173-181` n'encadre que `ADMIN` et `AUDITOR`.
- **Scénario :**
  - Un compte reçoit CDFM en rôle principal et OD et OP en délégation. Seul, il crée le dossier, le soumet (C1→C2) puis l'approuve par le raccourci C2→C4A. La ligne est imputée et le compte débité sans second regard.
  - De même, un compte CDCF + TGE crée, soumet et valide sa propre opération de réserve.
- **Portée :** le raccourci C2→C4A pour un OD + OP, qui n'a pas `liquidation:write`, reste légitime. Ce constat vise le cumul avec la saisie.
- **Correctif :**
  - Refuser, côté serveur, les transitions de validation et d'approbation, y compris la décision C4T→C4A, ainsi que la validation d'une opération du compte, lorsque l'utilisateur courant est le `createdBy` du dossier.
  - Compléter en phase 4 par des incompatibilités de rôles (saisie et validation, CDCF et TGE).
- **Décision requise :** l'effectif permet-il de rendre cette règle absolue ?

### Moyenne

#### P2-04 : modification et suppression de brouillons sans verrou ni version (CWE-362, CWE-367) — Vérifié en lecture, non rejoué

- **Emplacement :** `BE/liquidation/service/LiquidationService.java:192-198`, `:216`, `:223-231` ; `BE/compte/service/CompteReserveService.java:98-115`, `:127-134`.
- **Constat :**
  - Le statut est contrôlé sans `rowLocker`, alors que `changerStatut`, `soumettreOperation` et `validerOperation` verrouillent.
  - Le code ne contient ni `@Version` ni `@DynamicUpdate` : Hibernate réécrit toutes les colonnes, y compris le statut lu au départ.
- **Scénario :**
  - `PUT` lit une liquidation en C1. Une soumission est validée à cet instant. Le `PUT` écrit ensuite le nouveau montant et remet le statut à C1 : le journal indique « C2 », le dossier est revenu en brouillon.
  - Un `DELETE` dans la même fenêtre supprime un dossier qui vient d'être soumis.
  - Cas le plus grave, sur le compte : si une opération est soumise puis validée pendant la fenêtre, elle repasse en FR1 alors que le solde l'intègre déjà, puis peut être supprimée. Le solde n'est alors plus justifié.
- **Probabilité :** la fenêtre dure quelques millisecondes. Le cas le plus grave suppose deux actions enchaînées, donc un script et des comptes complices. Aucun mécanisme ne l'empêche, mais il n'est pas réalisable à la main.
- **Correctif :** appeler `rowLocker.lock(...)` avant le contrôle de statut dans ces quatre méthodes. `@Version` reste optionnel (modification de schéma).

#### P2-05 : refus et échecs métier absents du journal d'audit (CWE-778, OWASP A09) — Vérifié

- **Emplacement :** `BE/shared/workflow/WorkflowTransitions.java:45`, `:48` ; `BE/shared/security/DirectionScope.java:48` ; `BE/shared/exception/GlobalExceptionHandler.java:41-66` ; `BE/audit/service/AuditService.java:36-47`.
- **Constat :**
  - Les 403 métier (mauvais rôle, autre direction), les 403 de `@PreAuthorize` et les transitions interdites ne sont pas journalisés. Aucun écouteur d'événements d'autorisation n'existe.
  - La propagation `REQUIRED` de l'audit est un bon choix pour les succès : un lot annulé ne laisse pas de faux `SUCCESS`. Mais une trace écrite dans la transaction refusée serait annulée avec elle.
- **Scénario :** un CDFM enchaîne par script des `PATCH /api/liquidations/{id}/statut?statut=C4A`, ou un OD tente d'approuver sans délégation. Chaque tentative reçoit un 403 et le journal reste vide : l'auditeur ne voit pas ces essais.
- **Lien :** P1-07 ne couvre que les refus d'authentification.
- **Correctif :** journaliser en statut d'échec depuis les gestionnaires 403 et, pour les transitions, depuis un point situé hors de la transaction annulée (ou `REQUIRES_NEW`). Enregistrer l'utilisateur, le dossier et la transition demandée, avec un texte borné.

#### P2-06 : saisies du compte de réserve sans `@Valid` ni borne, dépassement de capacité du solde (CWE-20, CWE-190) — Vérifié

- **Emplacement :** `BE/compte/controller/CompteReserveController.java:62`, `:72` ; `BE/compte/dto/OperationCompteDTO.java:8-20` ; `BE/compte/service/CompteReserveService.java:187-189`, `:346-362`.
- **Constat :**
  - Le DTO n'a aucune annotation de validation. `validerSaisie` contrôle montant, type et libellé, mais il n'y a pas de plafond ni de limite de longueur.
  - L'addition du solde n'utilise pas `Math.addExact`.
- **Scénario :**
  - Un CDCF saisit un crédit de `9223372036854775807`, accepté à la saisie. Si le TGE le valide par inadvertance, en lot par exemple, le solde dépasse la capacité de `long` et devient très négatif sans erreur.
  - Une référence de plus de 100 caractères ou un libellé de plus de 300 provoquent un 500 au lieu d'un refus clair.
- **Portée :** côté liquidation, le montant reste borné par le disponible. Le risque de capacité concerne le compte.
- **Correctif :** ajouter `@Valid` et `@NotNull`, `@Positive`, `@Max(plafond)`, `@Size` sur le DTO, et `Math.addExact`/`subtractExact` dans les calculs de solde. **Décision requise :** valeur du plafond.

#### P2-07 : date et trimestre libres, contrôle d'ouverture contournable (CWE-20, CWE-840) — Vérifié

- **Emplacement :** `BE/liquidation/service/LiquidationService.java:117-118`, `:162-170`, `:180`, `:206` ; `BE/liquidation/dto/LiquidationDTO.java:42-43` ; `BE/compte/service/CompteReserveService.java:80`, `:111-113`.
- **Constat :**
  - Le trimestre est déclaré par le client et rien ne le relie à `dateLiquidation`.
  - La date peut être dans n'importe quelle année. Absente, elle provoque un 500 (colonne `NOT NULL`).
  - Un trimestre introuvable est traité comme ouvert (`trimestreObj != null && ...`).
  - L'ouverture n'est plus vérifiée à la soumission ni à l'approbation.
  - `dateOperation` du compte est également libre.
- **Scénario :**
  - T1 est clôturé. Le CDFM saisit une dépense datée de février en déclarant `trimestre=2`, et elle est acceptée.
  - Une opération de réserve datée de 2019 est comptée dans le solde après validation, mais échappe à un filtre d'historique sur les dates de l'exercice.
- **Correctif :**
  - Rendre la date obligatoire et l'exiger dans l'année de l'exercice ; dériver le trimestre de la date ou contrôler leur cohérence.
  - Refuser si le trimestre est introuvable.
  - Appliquer aussi la règle d'année à `dateOperation`.
- **Décision requise :** l'ouverture du trimestre doit-elle être revérifiée à l'approbation ?

#### P2-08 : prestataire désactivé accepté sur une liquidation (CWE-840) — Vérifié

- **Emplacement :** `BE/liquidation/service/LiquidationService.java:144-145` ; `BE/prestataire/model/Prestataire.java:55`.
- **Constat :** `findByPublicId` ne filtre pas sur `active`, et le service ne teste pas ce champ. Aucune restriction `@SQLRestriction` ou `@Where` n'existe dans le code.
- **Scénario :** un prestataire est désactivé. Un appel direct à l'API avec son `publicId` crée un dossier à son nom, qui peut suivre tout le circuit jusqu'au débit.
- **Correctif :** refuser un prestataire inactif à la création et à la modification. **Décision requise :** faut-il aussi bloquer l'approbation d'un dossier déjà en cours ?

#### P2-09 : taux d'ouverture trimestriel documenté mais non appliqué — À confirmer

- **Emplacement :** `docs/WORKFLOWS.md:170` ; `BE/shared/util/ErrorMessages.java:159-163` ; `BE/liquidation/service/LiquidationService.java:185-186` ; `docs/WORKFLOWS.md:102`.
- **Constat :**
  - La documentation prévoit un pourcentage du budget annuel liquidable par trimestre. `TAUX_EXCEEDED` et `TauxOuverture` n'apparaissent que dans `ErrorMessages`.
  - Le disponible ne dépend que de `montantPrevisionnel - montantExecute`.
  - `disponibleAvant` et `disponibleApres` ne sont pas stockés, contrairement à `docs/WORKFLOWS.md:102` : l'entité ne les porte pas et le mapper recalcule à la lecture `disponibleApres`.
- **Scénario :** si la règle est toujours en vigueur, un CDFM peut engager la totalité du crédit annuel dès T1, et les ordonnateurs peuvent l'approuver sans aucune alerte.
- **Décision requise :** règle abandonnée (corriger la documentation) ou oubliée (la mettre en œuvre) ?

### Faible

#### P2-10 : durcissements mineurs — Vérifié sauf mention

| # | Emplacement | Constat | Correctif |
|---|---|---|---|
| a | `BE/liquidation/service/LiquidationService.java:285-287` | Un `motif` envoyé sur une transition non rejet (C1→C2, C3A→C4A) est enregistré dans `motifRejet` : un dossier approuvé peut porter un faux motif de rejet | N'enregistrer le motif que pour C3B, C4B, C4R |
| b | `LiquidationService.java:217`, `:231-232` ; `BE/compte/service/CompteReserveService.java:116-119`, `:134-138` | Modifications sans valeurs avant/après et suppressions physiques sans référence ni montant : l'historique d'un brouillon est perdu | Écrire les anciennes et nouvelles valeurs, plus référence et montant à la suppression |
| c | `BE/compte/controller/CompteReserveController.java:28-31` ; `CompteReserveService.java:51-53`, `:364-377` | Un `GET` crée le compte s'il n'existe pas, y compris pour un profil en lecture seule (AUDITOR), sans trace | Lecture sans création ; création à l'ouverture de l'exercice ou au premier mouvement |
| d | `LiquidationService.java:332-342` | `/depassements` et `/depassements/refuses` n'appliquent pas `DirectionScope`. Sans effet aujourd'hui, seul le TGE ayant `compte:overdraft` et le périmètre global | Appliquer `resolveFilter` par défense en profondeur |
| e | `BE/liquidation/dto/LiquidationDTO.java:35-44` ; `LiquidationService.java:271-274` ; `BE/compte/model/OperationCompte.java:30`, `:51` | Pas de `@Size`. Un bénéficiaire proche de 300 caractères fait dépasser le libellé du débit (limite 300) : l'approbation échoue en 500 à chaque essai. Motif de rejet FR3B de plus de 500 caractères : 500 | `@Size` sur les champs, tronquer le libellé généré, borner les motifs |
| f | `BE/liquidation/controller/LiquidationController.java:91` ; `CompteReserveController.java:87`, `:95` | Listes de lot sans taille maximale : verrous et transaction d'autant plus longs | Plafonner la taille du lot |
| g | `LiquidationController.java:83` ; `CompteReserveController.java:105` | Motif transmis dans l'URL, donc susceptible de figurer dans les journaux d'accès | Le passer dans le corps de la requête |
| h | `LiquidationController.java:33` ; `LiquidationService.java:364` | À confirmer : tri client non filtré sur `getAll` ; une propriété inconnue donnerait probablement un 500 | Liste blanche, comme `ordreDuReleve` côté compte |
| i | `LiquidationService.java:111` (à comparer avec `:214`) | À la création, le bénéficiaire reste stocké même avec un prestataire, alors que la modification l'efface | Même règle à la création |
| j | `LiquidationService.java:236-294`, `:179-188` | `changerStatut` mêle autorisation, règles, imputation, débit et audit ; `getDisponible` cache un contrôle d'ouverture dans un calcul. Ce mélange rend les oublis difficiles à voir (P2-02, P2-07) | Extraire l'imputation et séparer les contrôles |
| k | `OperationCompteDTO.java:12` ; `LiquidationDTO.java:33` | À confirmer : un montant JSON décimal (`1000.9`) serait probablement tronqué par Jackson plutôt que refusé | Tester, et refuser les décimaux si c'est le cas |

## 3. Points vérifiés sans anomalie

| Point | Résultat | Références |
|---|---|---|
| Permissions par endpoint | Conformes à `docs/PERMISSIONS.md:76-95` | Les deux contrôleurs |
| ADMIN | Aucune permission liquidation ou compte selon la matrice : 403 | `docs/PERMISSIONS.md:112-133` |
| AUDITOR | Lecture seule (`liquidation:read`, `compte:read`) ; seul effet d'écriture : P2-10c | `docs/PERMISSIONS.md:116`, `:123` |
| Transitions | Étape sautée et retour arrière refusés ; C3B, C4A, C4B et C4R sont terminaux ; acteur vérifié en plus du graphe | `LiquidationService.java:65-76`, `WorkflowTransitions.java:42-53` |
| Délégation OP→OD | Un OD seul est refusé sur C3A→C4A et sur C2→C4A, qui exige `validate` + `approve` | `LiquidationService.java:69-72` |
| Direction (IDOR) | Filtre imposé côté serveur, contrôle sur écriture et lecture par ligne. Un compte sans périmètre global n'a de toute façon pas de permission de liquidation ; le compte de réserve n'est pas rattaché à une direction | `LiquidationService.java:82`, `:194`, `:225`, `:239`, `:349`, `:371` ; `DirectionScope.java:39-50` |
| Éléments figés | Modification et suppression limitées à C1 et FR1 (hors concurrence, P2-04) | `LiquidationService.java:196`, `:227` ; `CompteReserveService.java:101`, `:130` |
| Double dépense | Verrous dans l'ordre liquidation, ligne, compte ; disponible et solde relus après verrou ; pas de double débit | `LiquidationService.java:237`, `:251-259` ; `CompteReserveService.java:173-189` ; `RowLocker.java:15-16` |
| Calculs serveur | Soldes et statut jamais repris du client | `LiquidationService.java:106-121` ; `CompteReserveService.java:74-84` |
| Type des montants | `Long` en FCFA entiers, sans décimale ni flottant : pas de problème d'échelle (voir P2-10k pour l'entrée JSON) | Entités |
| Lots | Tout ou rien : les exceptions remontent et annulent la transaction | `TraitementParLot.java:22-32`, `GbufetException.java:6` |
| Rejets | Motif exigé pour C3B, C4B, C4R et FR3B ; statuts et motifs conservés ; rejet en lot refusé | `LiquidationService.java:75`, `:283-287` ; `CompteReserveService.java:225-230` |
| Injection | Requêtes paramétrées, `Specification`, tri du relevé imposé | Repositories, `CompteReserveService.java:296-300` |
| Mass assignment | Aucune entité exposée, champs copiés un à un | Services |

## 4. Écarts de documentation à arbitrer (pas des failles)

- **ATGE :** `CLAUDE.md` indique « Consultation », mais la matrice lui donne `compte:write`. Il peut donc modifier ou supprimer tout brouillon FR1, y compris ceux du CDCF.
- **AUDITOR :** `docs/PERMISSIONS.md:169` dit « supervision uniquement », alors que les lignes 116 et 123 lui donnent la lecture du compte et des liquidations.
- **ADAM :** `docs/WORKFLOWS.md:111` le cite pour la création, mais la matrice ne lui donne aucune permission de liquidation.
- **`docs/WORKFLOWS.md:153` :** n'indique pas CDCF parmi les rôles ayant `compte:read`.

## 5. Lots de correctifs

| Lot | Constats | Contenu | Prérequis |
|---|---|---|---|
| 1 | P2-01 | Compteur de références sans réutilisation, 409 explicite | Modification de schéma et reprise du numéro existant |
| 2 | P2-04 | `rowLocker.lock` dans les quatre méthodes | Aucun |
| 3 | P2-06, P2-10e, f | Validation et bornes des DTO, calculs exacts, taille des lots, libellé de débit | Décision : plafond de montant |
| 4 | P2-02, P2-07 | Contrôle d'exercice ouvert, fermeture des trimestres, cohérence date/trimestre | Décision : dossiers en cours à la clôture, contrôle à l'approbation |
| 5 | P2-03 | Refus de traiter son propre dossier | Décision : règle absolue ou non ; à compléter en phase 4 |
| 6 | P2-05 | Journalisation des refus métier | Aucun |
| 7 | P2-08 | Refus d'un prestataire inactif | Décision : dossiers en cours |
| 8 | P2-10 (a, b, c, d, g, h, i, j, k) | Durcissements restants | Aucun ; h et k à tester d'abord |

P2-09 ne donne lieu à un lot qu'après décision de l'utilisateur.

**Priorités :**
1. Lot 1 : une suppression ordinaire peut bloquer toutes les créations de l'exercice.
2. Lot 4 : l'exercice clos n'est pas protégé.
3. Lot 5 : la séparation des tâches ne repose aujourd'hui que sur l'attribution des rôles.

## 6. À traiter dans une phase ultérieure

- **Phase 3 :**
  - la ligne peut-elle quitter D4A alors qu'un dossier est en cours ? (`LiquidationService.java:84` ne contrôle ce statut qu'à la création, pas à la transition vers C4A) ;
  - changement direct du statut d'un exercice (`ExerciceBudgetaireService.java:106-107`) ;
  - cohérence de `montantPrevisionnel` après aménagement.
- **Phase 4 :** incompatibilités de rôles (P2-03), contrôle de l'écart de rôles signalé dans `docs/Comptes.md:65-72`.
- **Phase 5 :** règles propres au module prestataire (P2-08).

## 7. Fichiers lus et limites

**Lus avec l'outil de lecture (20, limite atteinte) :**
- `docs/audit/PLAN.md` ;
- `docs/PERMISSIONS.md` (lignes 62-69) et `docs/WORKFLOWS.md` (lignes 94-178) ;
- `BE/liquidation/` : `controller/LiquidationController.java`, `service/LiquidationService.java`, `repository/LiquidationRepository.java`, `dto/LiquidationDTO.java`, `model/Liquidation.java` ;
- `BE/compte/` : `controller/CompteReserveController.java`, `service/CompteReserveService.java`, `repository/OperationCompteRepository.java`, `repository/CompteReserveRepository.java`, `dto/OperationCompteDTO.java`, `model/CompteReserve.java`, `model/OperationCompte.java` ;
- `BE/shared/` : `workflow/WorkflowTransitions.java`, `security/DirectionScope.java`, `persistence/RowLocker.java`, `util/TraitementParLot.java`, `exception/GlobalExceptionHandler.java` (lignes 38-67).

**Écart signalé : recherches `Grep` ciblées, sans lecture complète, sur des fichiers au-delà des 20 :**
- documents : `docs/audit/phase-1-rapport.md`, `docs/Comptes.md`, `docs/scripts/init.sql`, autres parties de `docs/PERMISSIONS.md` et `docs/WORKFLOWS.md` ;
- service et modèle : `BE/audit/service/AuditService.java`, `BE/budget/service/ExerciceBudgetaireService.java`, `BE/budget/service/AmenagementBudgetaireService.java`, `BE/budget/model/ExerciceBudgetaire.java`, `BE/budget/model/LigneBudgetaire.java`, `BE/budget/model/Trimestre.java`, `BE/prestataire/model/Prestataire.java`, `BE/prestataire/repository/PrestaireRepository.java`, `BE/liquidation/mapper/LiquidationMapper.java`, `BE/shared/model/BaseEntity.java` ;
- recherches par dossier : paquet `BE/iam`, `BE/shared/exception`, `BE/shared/config`, `BE/shared/util/ErrorMessages.java`, ensemble de `BE` (motifs `@Version`, `@DynamicUpdate`, `@SQLRestriction`, `@Where`, événements d'autorisation), et `application-*.yml` limité à `ddl-auto` et `max-page-size`. Aucun fichier `.env*` n'a été lu.

**Non examiné :**
- `BE/compte/mapper/OperationCompteMapper.java`, `BE/liquidation/repository/LiquidationStatutRepository.java`, `BE/compte/dto/CompteReserveDTO.java` (seulement vu via sa construction dans le service), `BE/compte/model/TypeOperation.java`, `BE/liquidation/model/LiquidationStatut.java`, `BE/liquidation/model/TypeLiquidation.java` ;
- le frontend, donc la visibilité effective des rejets à l'écran (seule leur disponibilité par l'API est vérifiée) ;
- le contenu réel des bases : permissions effectives des rôles, présence de la contrainte unique et des `CHECK` (la matrice documentaire a servi de référence ; `docs/Comptes.md:65-72` signale un écart passé sur les rôles OD et OP à vérifier sur une base existante).

**Non exécuté :** tests dynamiques, rejeu des scénarios concurrents (P2-04), comportement réel de Jackson et de Spring Data (P2-10h, k).
