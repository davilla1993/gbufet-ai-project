# Audit de sécurité SIGEFE : phase 4, gestion des comptes et permissions (IAM)

Date : 2026-11-05. Rapport de l'agent `security-auditor`. Périmètre : `UserController`, `RoleController`, `PermissionController`, `DirectionController`, `PosteController`, `AuditLogController`, leurs services, DTO, mappers et repositories. Comparaison avec `docs/Comptes.md`, `docs/PERMISSIONS.md` et `docs/scripts/init.sql` (lecture seule).

`BE/` = `gbufet-backend/src/main/java/com/dgtcp/gbufet_backend`.

**Statuts :**
- **Vérifié** : constaté à la lecture du code, non rejoué à l'exécution.
- **À confirmer** : dépend d'un comportement d'exécution ou d'un fichier non lu.

## 1. Synthèse

| Gravité | Nombre | Constats |
|---|---:|---|
| Critique | 0 | |
| Élevée | 3 | P4-01 à P4-03 |
| Moyenne | 3 | P4-04 à P4-06 |
| Faible | 2 (dont 1 regroupé) | P4-07, P4-08 |

Trois défauts dominent :
1. L'administrateur peut prendre le contrôle de n'importe quel compte métier. Il change l'adresse email du compte, puis réinitialise son mot de passe : le mot de passe provisoire arrive dans une boîte qu'il contrôle. Cela contredit `PERMISSIONS.md:178` (« l'administrateur ne les voit jamais »).
2. `role:write` permet d'ajouter à un rôle métier n'importe quelle permission : celles de l'IAM (`user:write`, `role:write`), celle du journal (`audit:read`) ou un cumul saisie + validation. Seuls les rôles ADMIN et AUDITOR sont protégés.
3. La règle de non-cumul approuvée en phase 2 n'est pas codée. `assertRoleCombination` ne contrôle que le rôle ADMIN. De plus, le contrôle « propre dossier » ne regarde que le créateur : un compte qui cumule saisie et validation peut modifier le brouillon d'un collègue, puis le valider.

Les protections de l'auditeur et le cloisonnement du rôle ADMIN sont complets sur les routes existantes. La révocation des sessions est saine : version du jeton, permissions relues en base à chaque requête. Le journal d'audit n'est accessible qu'en lecture.

**Points hérités des phases précédentes :**

| # | Point | Réponse | Constat |
|---|---|---|---|
| 1 | Règle de non-cumul approuvée (phase 2, SUIVI.md:62) | Absente du code | P4-03 |
| 2 | `budget:create` + `budget:validate`, `virement:write` + `budget:validate` (phase 3) | Aucun contrôle aujourd'hui. L'OD détient la seconde paire dans son propre rôle (`init.sql:169-173`) | P4-03, D3 |
| 3 | Permissions sans effet après la phase 3 | Confirmé pour les quatre | Section 4 |
| 4 | Écarts de `Comptes.md:65-72` (OD sans `adopt`/`approve`, OP sans `validate`) | Conformes dans `init.sql:167-186`. Base vierge : rien à vérifier en base | - |
| 5 | Écarts de documentation ATGE, AUDITOR, ADAM | Confirmés | Section 4 |

## 2. Constats

### Élevée

#### P4-01 : prise de contrôle d'un compte par changement d'email puis réinitialisation (OWASP A01, A07, CWE-640, CWE-284) — Vérifié

- **Emplacement :** `BE/iam/service/UserService.java:93-118` (`updateUser`, email modifié ligne 106), `:198-217` (`resetPassword`) ; `BE/iam/dto/UserUpdateDTO.java:32-33`.
- **Constat :**
  - `updateUser` modifie l'email d'un compte (sauf auditeur) sans aucun contrôle particulier.
  - Il ne prévient pas l'ancienne adresse et ne coupe pas les sessions.
  - Le journal ne garde ni l'ancienne ni la nouvelle valeur : seul le libellé « Mise à jour du profil utilisateur » est inscrit (ligne 116).
  - `resetPassword` envoie le mot de passe provisoire à l'adresse en base, donc à la nouvelle.
  - Si la double authentification est active, les codes de connexion partent eux aussi à cette adresse. Le contrôle ne la protège donc pas.
  - La seule contrainte est `@InstitutionalEmail` et l'unicité : une boîte institutionnelle que l'administrateur contrôle suffit. À confirmer selon `InstitutionalEmailPolicy`, non lu.
- **Scénario :** l'administrateur remplace l'email du compte OP par une boîte qu'il lit, réinitialise le mot de passe, se connecte comme OP et approuve des liquidations. Le journal attribue ces approbations à l'OP.
- **Correctif :** selon D1. Recommandé :
  - un changement d'email coupe les sessions (`revokeSessions`) et envoie un avis à l'ancienne adresse ;
  - le journal inscrit l'ancienne et la nouvelle adresse ;
  - `resetPassword` est refusé quand le dernier changement d'email date de moins de 24 h et a été fait par le même administrateur. Il faut donc conserver dans `User` la date et l'auteur du changement. Le refus est inscrit au journal.
- **Risque résiduel, à accepter :** l'administrateur peut toujours créer un nouveau compte métier à son adresse (`createUser:50-85`). Ce compte apparaît sous un nouveau nom, il est donc visible au journal et dans la liste des comptes. Cela ne permet pas d'usurper une identité existante.

#### P4-02 : la modification des permissions d'un rôle n'est bornée que pour ADMIN et AUDITOR (OWASP A01, CWE-269, CWE-266) — Vérifié

- **Emplacement :** `BE/iam/service/RoleService.java:51-64` ; `BE/iam/service/AdminSafeguards.java:77-81`.
- **Constat :**
  - `assertPermissionAllowed` n'agit que si le rôle est ADMIN, et `assertRoleEditable` ne protège que AUDITOR.
  - Sur les autres rôles, n'importe quelle permission peut être ajoutée :
    - `audit:read` et `menu:supervision` : le journal sort du seul AUDITOR ;
    - `user:write`, `role:write`, `2fa:manage` : un profil métier reçoit des pouvoirs IAM ;
    - un cumul comme `liquidation:validate` ajouté au CDFM, qui a déjà `liquidation:write`.
  - Les permissions étant relues en base à chaque requête (`CustomUserDetailsService.java:37-38`), l'effet est immédiat pour tous les titulaires du rôle.
- **Scénario :** l'administrateur ajoute `user:write` au rôle OD. Un compte OD peut alors changer l'email d'un CDFM et réinitialiser son mot de passe (P4-01), ce qui contourne le garde-fou « propre compte ».
- **Correctif :** dans `AdminSafeguards`, découper les permissions en familles et appliquer les règles suivantes dans `addPermissionToRole`, avec refus inscrit au journal :
  - `IAM_ONLY` (`user:*`, `role:*`, `poste:*`, `2fa:manage`, `dashboard:admin`, `menu:admin`) : réservée à ADMIN ;
  - `AUDIT_ONLY` (`audit:read`, `menu:supervision`, `dashboard:auditor`) : jamais attribuable par l'application ;
  - le nouvel ensemble de permissions du rôle, et celui de chaque compte qui le détient (rôle principal ou additionnel), passe la règle de non-cumul de P4-03.

  Les permissions déjà partagées aujourd'hui restent hors de ces familles (`direction:read`, `direction:write`, `menu:settings`, `scope:all-directions`). Voir D2.

#### P4-03 : règle de non-cumul absente, et contrôle « propre dossier » fondé sur le seul créateur (OWASP A04, CWE-284, CWE-654) — Vérifié, sauf le scénario de modification, à confirmer

- **Emplacement :** `BE/iam/service/AdminSafeguards.java:69-75` ; `BE/iam/service/UserService.java:56` (création), `:129-134` (rôle principal), `:158-163` (rôles additionnels) ; `BE/shared/workflow/PropreDossier.java:29` (`getCreatedBy`).
- **Constat :**
  - Aucun contrôle sur l'union des permissions attribuées. Par exemple, on peut donner à un CDFM le rôle additionnel OD ou OP (`liquidation:write` avec `validate` ou `approve`), ou à un ATGE ou CDCF le rôle additionnel TGE (`compte:write` avec `compte:validate`).
  - Le contrôle « propre dossier » compare seulement le créateur. Rien dans `liquidation/` ni `compte/` ne réserve au créateur la modification d'un brouillon. À confirmer à la lecture de `LiquidationService.update`.
- **Scénario :** un CDFM qui a le rôle additionnel OD modifie le brouillon C1 d'un collègue (montant, prestataire), le soumet, puis le valide. Le contrôle « propre dossier » ne bloque rien, car le créateur est le collègue.
- **Correctif :** ajouter `AdminSafeguards.assertSeparationOfDuties(Collection<Role>)`. Elle calcule l'union des permissions des rôles et refuse les paires incompatibles :
  - `liquidation:write` avec `liquidation:validate` ou `liquidation:approve` (approuvé) ;
  - `compte:write` avec `compte:validate` (approuvé) ;
  - `budget:create` avec `budget:validate` ou `budget:adopt`, et `liquidation:write` avec `compte:overdraft` (selon D3).

  L'appeler dans `createUser`, `updateUserRole`, `updateAdditionalRoles` et `RoleService.addPermissionToRole` (P4-02). Inscrire chaque refus au journal. La délégation OP→OD (OD + OP) reste permise : aucune des paires ne la touche.

### Moyenne

#### P4-04 : l'état « inactif » d'un rôle n'a aucun effet (CWE-285, CWE-696) — Vérifié

- **Emplacement :** `BE/iam/service/RoleService.java:38-49` ; `BE/auth/security/CustomUserDetailsService.java:37-38` ; `BE/iam/service/UserService.java:54-56`, `:124-125`, `:149-150`.
- **Constat :**
  - `toggleRoleStatus` change `role.active`, mais rien ne lit ce champ : le chargement des permissions ignore l'état du rôle.
  - Un rôle inactif reste attribuable à la création, en rôle principal et en délégation.
- **Scénario :** l'administrateur désactive le rôle OP pour suspendre une délégation. Les comptes concernés continuent d'approuver, alors que l'écran affiche le rôle comme inactif.
- **Correctif :** selon D4. Recommandé : ignorer les rôles inactifs dans `CustomUserDetailsService`, refuser l'attribution d'un rôle inactif, interdire la désactivation du rôle ADMIN.

#### P4-05 : piste d'audit incomplète sur l'IAM (OWASP A09, CWE-778) — Vérifié

- **Emplacement :** `BE/iam/service/UserService.java:116`, `:138` ; `BE/shared/exception/GlobalExceptionHandler.java:260` ; `BE/iam/service/AdminSafeguards.java` (toutes les méthodes `assert*`).
- **Constat :**
  - `UPDATE` (profil) n'inscrit ni l'avant ni l'après : email, téléphone, poste, direction.
  - `UPDATE_ROLE` n'inscrit pas l'ancien rôle.
  - Les refus des garde-fous (tentative sur l'auditeur, sur son propre compte, permission métier ajoutée à ADMIN, cumul refusé) sont des `BusinessException`, non journalisées. Seuls les refus 403 passent par `RefusAuditRecorder`.
- **Scénario :** un administrateur multiplie les tentatives sur le compte auditeur, ou déplace un agent dans une autre direction puis le remet. L'auditeur ne voit ni les tentatives ni la valeur intermédiaire.
- **Correctif :** inscrire l'avant et l'après dans `updateUser` et `updateUserRole`. Journaliser les refus de `AdminSafeguards` en statut FAILED, dans leur propre transaction (même mécanisme que `PropreDossierAuditor` et `RefusAuditRecorder`).

#### P4-06 : attribution des rôles sans verrou (CWE-362, CWE-367) — Vérifié

- **Emplacement :** `BE/iam/service/UserService.java:120-174` ; `BE/iam/service/RoleService.java:51-64`.
- **Constat :** `updateUserRole` et `updateAdditionalRoles` lisent le compte sans verrou, puis contrôlent la combinaison sur un état qui peut changer entre-temps. Une fois P4-03 en place, deux requêtes simultanées passeront chacune le contrôle. Même course entre `addPermissionToRole` et une attribution.
- **Scénario :** l'administrateur envoie en même temps un rôle principal CDFM et un rôle additionnel OD, et obtient le cumul interdit.
- **Correctif :** verrou d'écriture sur le compte dans les deux méthodes d'attribution. Dans `addPermissionToRole`, verrouiller le rôle, puis les comptes qui le détiennent, dans un ordre stable.

### Faible

#### P4-07 : référentiel des directions modifiable par quatre rôles métier (OWASP A01, CWE-269) — Vérifié, à arbitrer

- **Emplacement :** `init.sql:146`, `:155`, `:170`, `:181` (`direction:write` pour ADAM, CDFM, OD, OP) ; `BE/organisation/controller/DirectionController.java:34-51` ; `BE/organisation/service/DirectionService.java:52-92`.
- **Constat :** ces rôles peuvent créer, renommer, désactiver et supprimer une direction inutilisée. Changer le code d'une direction utilisée est refusé, mais son nom reste modifiable. C'est conforme à la matrice (`PERMISSIONS.md:85`), mais cela contredit « ADMIN : gestion IAM et référentiels ».
- **Scénario :** un CDFM renomme la direction d'un service. Les écrans affichent un libellé erroné, et le journal ne garde pas l'ancien nom.
- **Correctif :** inscrire l'ancien et le nouveau nom au journal (`DirectionService.java:71-72`). La répartition de `direction:write` relève de la matrice, sans modification d'`init.sql`.

#### P4-08 : durcissements regroupés — Vérifié, sauf mention

- a) `PUT /api/users/{id}/additional-roles` reçoit un `List<String>` sans `@Valid`, sans taille maximale et sans refus des éléments nuls (`UserController.java:59-63`). **Correctif :** DTO dédié, avec `@NotNull`, `@Size(max = 10)` et `@NotBlank` sur chaque élément.
- b) `UserCreateDTO` et `UserUpdateDTO` n'ont pas de `@Size(max)` sur le nom, le prénom et le matricule, alors que les colonnes sont bornées (`User.java:22-40`). **Correctif :** bornes alignées sur les colonnes.
- c) `AuditService.java:137` : `ActionStatus.valueOf(status)` lève `IllegalArgumentException`, probablement une 500 (à confirmer). **Correctif :** paramètre typé `AuditLog.ActionStatus`.
- d) Filtres `LIKE` (`AuditService.java:143-144`, `UserSpecifications.java:31-37`) : pas d'injection, mais `%` et `_` ne sont pas échappés. **Correctif :** les échapper.
- e) Un administrateur peut retirer `user:write` ou `role:write` du rôle ADMIN (`RoleService.java:66-78`). Plus personne ne peut alors administrer depuis l'application. **Correctif :** refuser ce retrait.
- f) `updateUserRole` accepte comme rôle principal un rôle déjà présent en délégation, et le doublon reste (`UserService.java:129-135`). **Correctif :** retirer ce rôle des rôles additionnels.
- g) Taille de page : aucune borne explicite sur `/api/users` ni sur `/api/audit-logs` (à confirmer selon la configuration). **Correctif :** `spring.data.web.pageable.max-page-size: 100`.
- h) Direction ou poste inactifs attribuables à un compte (`UserService.java:51-59`, `:98-102`). **Correctif :** refuser l'attribution d'une direction ou d'un poste inactif.

## 3. Points vérifiés sans anomalie

- **Auditeur hors de portée de l'administrateur :** `assertNotAuditorAccount` dans `updateUser`, `updateUserRole`, `updateAdditionalRoles`, `toggleUserStatus`, `resetPassword` et `unlockUser` ; `assertAssignable` sur la création, le rôle principal et les délégations ; `assertRoleEditable` sur l'état et les permissions du rôle AUDITOR.
- **ADMIN cantonné :** seulement les 13 permissions de `ADMIN_PERMISSIONS` (`AdminSafeguards.java:32-36`), sans `audit:read` ni `menu:supervision`. Aucun cumul avec un autre rôle (`:69-75`).
- **Propre compte :** rôle, délégations, état et mot de passe ne se modifient pas sur son propre compte (`UserService.java:130`, `:159`, `:180`, `:201`).
- **Sessions :** désactivation, réinitialisation, changement de rôle, de délégation ou de direction incrémentent `tokenVersion` (`User.java:110-111`) ; `JwtUtil.isTokenValid` (`:87-90`) compare cette version et l'état actif à chaque requête ; les permissions sont relues en base à chaque requête.
- **Données renvoyées :** `UserDTO` et `UserMapper` n'exposent ni le hash, ni `tokenVersion`, ni de donnée 2FA.
- **Pas de mass assignment :** DTO sans rôle libre, état ni mot de passe. `RoleController` n'a ni création, ni suppression, ni modification du nom d'un rôle.
- **Pas de suppression de compte** par l'API. IAM global, réservé à `user:*` et `role:*`, que seul ADMIN détient (`init.sql:215-218`).
- **Journal d'audit :** uniquement `GET /api/audit-logs` et `GET /stats`, sous `audit:read`, détenu par le seul AUDITOR. Aucune écriture, modification ni suppression par l'API. `@Query` statiques, aucun `nativeQuery`.
- **Énumération :** aucune route publique ne recherche par email ou par matricule.
- **Écarts de `Comptes.md:65-72` :** corrigés dans `init.sql`.

## 4. Écarts de documentation à arbitrer (pas des failles)

1. **Permissions sans effet :** `ligne:write`, `transfert:write`, `reaffectation:write`, `exercice:write`. Aucune référence dans `gbufet-backend/src/main` ni dans `gbufet-app/src`, seulement dans `DirectionScopeTest.java:58`. Elles figurent dans `PERMISSIONS.md` et `Comptes.md`. Recommandation : les marquer « sans effet » dans la documentation ; `init.sql` reste tel quel.
2. **ATGE :** `CLAUDE.md:136` et `README.md:185` disent « Consultation », alors que `init.sql:207` lui donne `compte:write`. `USER_GUIDE.md:44` est exact. Recommandation : aligner `CLAUDE.md` et `README.md` sur le guide.
3. **AUDITOR :** `CLAUDE.md:139`, `README.md:193` et `PERMISSIONS.md:169` disent « supervision uniquement », alors qu'il lit aussi les données métier (`init.sql:225-227`). Recommandation : « lecture seule : journal d'audit et consultation des données métier ».
4. **ADAM :** `README.md:180`, `:248`, `WORKFLOWS.md:12`, `:74`, `:111` lui attribuent la création des liquidations, sans permission dans `init.sql:145-149`. Recommandation : corriger la documentation (CDFM seul).
5. **`direction:write` sur ADAM, CDFM, OD, OP (P4-07) :** à confirmer comme choix métier.
6. **`Comptes.md` :** pas de section ADMIN ni AUDITOR. Recommandation : les ajouter (contenu de `init.sql:215-227`).

## 5. Lots de correctifs

| Lot | Constats | Contenu | Prérequis |
|---|---|---|---|
| 1 | P4-03, P4-02, P4-06 | `assertSeparationOfDuties` et familles `IAM_ONLY`/`AUDIT_ONLY` dans `AdminSafeguards` ; appels dans `createUser`, `updateUserRole`, `updateAdditionalRoles` et `addPermissionToRole` ; verrous sur le compte et le rôle | D2, D3 |
| 2 | P4-01, P4-05, P4-07 (journal) | Changement d'email (sessions coupées, avis, date et auteur conservés, réinitialisation selon D1) ; avant et après au journal ; refus des garde-fous journalisés | D1 ; lot 1 |
| 3 | P4-04, P4-08 e | Rôles inactifs ignorés et non attribuables, rôle ADMIN non désactivable, `user:write` et `role:write` non retirables du rôle ADMIN | D4 |
| 4 | P4-08 a, b, c, d, f, g, h | Bornes des DTO, paramètre `status` typé, échappement `LIKE`, doublon de rôle, taille de page, direction ou poste inactif refusé | Aucun |
| 5 | Section 4 | `CLAUDE.md`, `README.md`, `WORKFLOWS.md`, `PERMISSIONS.md`, `Comptes.md`, `USER_GUIDE.md` | Lots 1 à 3 |

## Décisions requises

**D1. Fermer la prise de contrôle par l'email (P4-01).**
- (a) Bloquer la réinitialisation pendant 24 h après un changement d'email fait par le même administrateur.
- (b) Se contenter d'avertir l'ancienne adresse et de journaliser.
- (c) Interdire à l'application de modifier l'email.

Recommandation : (a) avec l'avis de (b).

**D2. Qui peut recevoir quelles permissions (P4-02).**
- (a) Familles `IAM_ONLY` et `AUDIT_ONLY`, plus la règle de non-cumul ; l'administrateur garde la main sur les permissions métier des rôles métier.
- (b) Figer toutes les permissions des rôles métier.

Recommandation : (a).

**D3. Paires couvertes par la règle de non-cumul (P4-03).**
- Approuvées : `liquidation:write` avec `validate` ou `approve` ; `compte:write` avec `compte:validate`.
- Proposées : `budget:create` avec `budget:validate` ou `budget:adopt` ; `liquidation:write` avec `compte:overdraft`.
- `virement:write` avec `budget:validate` : ne pas l'inclure, l'OD a les deux dans son propre rôle. La règle « propre dossier » de la phase 3 couvre ce risque.
- Effet à connaître : avec un seul détenteur de `budget:validate`, un aménagement créé par l'OD ne peut être approuvé par personne ; seul son rejet est possible. À dire dans le guide.

**D4. Rôle inactif (P4-04).**
- (a) Lui donner un effet : plus de permissions, plus d'attribution, rôle ADMIN non désactivable.
- (b) Retirer le bouton d'activation et de désactivation.

Recommandation : (a).

## 6. À traiter dans une phase ultérieure

- **Phase 5 :** écrans IAM Angular (affichage des refus de cumul, de la règle sur l'email et de l'état des rôles ; rôle AUDITOR et rôles inactifs non proposés).
- **Liquidations et compte :** confirmer qu'un brouillon peut être modifié par un autre que son créateur (scénario de P4-03) et, le cas échéant, traiter aussi le dernier auteur d'une modification comme créateur.

## 7. Fichiers lus et limites

**Lus (13, par plages) :** `docs/audit/SUIVI.md`, `docs/audit/PLAN.md` (l. 20-49), `docs/audit/phase-3-rapport.md` (l. 1-54), `docs/Comptes.md`, `docs/PERMISSIONS.md` (l. 108-187), `docs/scripts/init.sql` (l. 140-304), `BE/iam/service/UserService.java`, `BE/iam/service/AdminSafeguards.java`, `BE/iam/service/RoleService.java`, `BE/auth/security/CustomUserDetailsService.java`, `BE/audit/controller/AuditLogController.java` (l. 20-52), `BE/audit/service/AuditService.java` (l. 30-155), `BE/organisation/service/DirectionService.java` (l. 30-93).

**Consultés seulement par recherche ciblée :** les six contrôleurs du périmètre, `TwoFaAdminController`, les DTO et mappers `iam`, `User.java`, `UserRepository`, `UserSpecifications`, `AuditLogRepository`, `JwtUtil`, `JwtAuthFilter`, `GlobalExceptionHandler`, `PropreDossier`, `PropreDossierAuditor`, les `@PreAuthorize` des contrôleurs métier, `README.md`, `WORKFLOWS.md`, `USER_GUIDE.md`, `CLAUDE.md`.

**Non examinés :** `PosteService`, `PermissionService`, `RoleRepository`, `PermissionRepository`, `TemporaryPasswordMailer`, `TemporaryPasswordGenerator`, `InstitutionalEmailPolicy`, `AuthService`, `PasswordService`, `docs/scripts/auditeur.sql`, `application*.yml`, `LiquidationService` et `CompteReserveService` (droits de modification d'un brouillon), écrans IAM Angular, `UserRoleUpdateDTO` et `UserUpdateDTO` en entier.

**Limites :** constats issus de la lecture du code, non rejoués. Aucun accès à une base.
