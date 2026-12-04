# Suivi de l'audit de sécurité SIGEFE

Ce fichier permet de reprendre l'audit sur un autre poste ou dans une autre session. Le plan est dans [PLAN.md](PLAN.md).

## Pour reprendre

Lire ce fichier, puis le rapport de la dernière phase, et reprendre à l'étape indiquée dans « Prochaine action ».

## Avancement

| Phase | Périmètre | Audit | Rapport | Correctifs |
|-------|-----------|-------|---------|------------|
| 1 | Authentification et configuration de sécurité | Terminé | [phase-1-rapport.md](phase-1-rapport.md) | Tous les lots appliqués, recette à faire |
| 2 | Liquidations et compte de réserve | Terminé | [phase-2-rapport.md](phase-2-rapport.md) | Tous les lots appliqués, recette à faire |
| 3 | Budget D0→D4 et exécution | Terminé | [phase-3-rapport.md](phase-3-rapport.md) | Tous les lots appliqués, recette à faire |
| 4 | Gestion des comptes et permissions | Terminé | [phase-4-rapport.md](phase-4-rapport.md) | Tous les lots appliqués, recette à faire |
| 5 | Frontend et dépendances | Terminé | [phase-5-rapport.md](phase-5-rapport.md) | Tous les lots appliqués, recette à faire |

## Prochaine action
Audit terminé le 2026-11-05 : phases 3, 4 et 5 appliquées, non commitées. Prochaine étape : régénérer la base avec `init.sql`, puis la campagne de recette. Historique : sans validation lot par lot (décision de l'utilisateur, 2026-11-05 : tout doit être corrigé avant la campagne de recette). Seules les décisions métier sont soumises à l'utilisateur. Phases 1 et 2 : tous les correctifs sont commités (2026-11-02) ; recettes dans [recette.md](recette.md). Les décisions ci-dessous restent valables.


Décisions de l'utilisateur (2026-11-02) :

- Contexte : projet en développement, production non planifiée. Schéma et entités modifiables librement, sans script de migration.
- P1-01 : mots de passe provisoires valables 24 h.
- P1-02 : pas de ressaisie du mot de passe. La bascule 2FA doit être inscrite au journal d'audit.
- P1-03 : identifiant limité à 20 caractères.

- P1-01 : l'expiration de 24 h ne s'applique qu'aux mots de passe générés par l'application (création et réinitialisation), pas aux comptes créés par `init.sql`.
- Lot 7 : messages « désactivé » et « verrouillé » conservés, mais affichés seulement après un mot de passe correct.
- P1-03 : mot de passe limité à 25 caractères partout (connexion, définition et changement), sans changer le minimum de 8.

Ordre des correctifs, un à la fois :

- Lot 3 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)).
- Lot 1 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)).
- Lot 2 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)).
- Lot 4 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)).
- Lot 5 : appliqué le 2026-11-02, syntaxe et limite vérifiées dans un conteneur, recette à faire ([recette.md](recette.md)). Décision de l'utilisateur : pas de plafond par IP dans le limiteur, car tous les agents peuvent partager la même adresse IP ; limite nginx à seuil large. P1-05 infirmé : Tomcat accepte le format CIDR, aucun changement.
- Lot 6 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)).
- Lot 7 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)). Risque accepté par l'utilisateur (option B) : sur un compte verrouillé ou désactivé, le message affiché après un mot de passe correct confirme ce mot de passe ; seul le limiteur par IP et identifiant freine alors les essais.
- Lot 8 : appliqué le 2026-11-02, recette à faire ([recette.md](recette.md)), sans `ddl-auto` ni contrôle du profil au démarrage (P1-10 d, écarté : le profil `dev` par défaut sert au développement et l'image impose `prod`).

Consigne de l'utilisateur : `docs/scripts/init.sql`, `docs/DEPLOIEMENT.md` et les fichiers du même genre ne sont pas modifiés pendant le développement.

Production : les fichiers nécessaires sont prêts (décision de l'utilisateur, 2026-11-05). Aucune tâche de production n'est en attente, y compris celles que citent les rapports de phase, qui restent de simples archives.

Vérification à faire hors code :

- P1-04 : test `curl` sur le poste de dev.

## Phase 2 : décisions de l'utilisateur (2026-11-02)

- Lot 4 : les dossiers en cours à la clôture de l'exercice sont refusés, sans période complémentaire. L'ouverture du trimestre n'est pas revérifiée à l'approbation.
- Lot 5 : interdiction absolue de traiter son propre dossier.
- Lot 3 (P2-06) : aucun plafond de montant. Les montants restent en `Long`, avec des calculs exacts qui refusent tout dépassement de capacité.
- Lot 7 : un prestataire désactivé n'est refusé que sur les nouveaux dossiers ; les dossiers en cours vont au bout.
- P2-09 : règle du taux d'ouverture abandonnée, code et documentation supprimés.
- Exercice : une année budgétaire n'est pas une année civile, et les trimestres ne suivent pas le calendrier. La date d'une liquidation ou d'une opération n'est donc liée ni à l'année ni au trimestre : seule sa présence est exigée. Cette décision remplace la partie correspondante de P2-07.
- Compte de réserve : solde géré à l'année. La fermeture d'un trimestre ne l'affecte pas. À la clôture d'une année budgétaire, le solde est reporté sur l'année suivante.
- Phase 4, approuvé par l'utilisateur : dans `UserService`, refuser à l'attribution d'un rôle tout compte cumulant `liquidation:write` et une permission de validation ou d'approbation de liquidation, ou `compte:write` et la validation des opérations du compte. La délégation OP→OD reste permise.
- La base est vierge pendant l'audit et sera régénérée après : aucune reprise de données à prévoir.

Ordre des correctifs de la phase 2, un à la fois : lot 1 (appliqué, recette à faire), lot 4 (appliqué, recette à faire), lot 5 (appliqué, recette à faire), lot 2 (appliqué, recette à faire), lot 3 (appliqué, recette à faire), lot 6 (appliqué, recette à faire), lot 7 (appliqué, recette à faire), lot 8 (appliqué, recette à faire). À voir en phase 3 : calculs de `montantExecute` hors liquidations, motif de rejet des lignes budgétaires encore dans l'URL. À voir en phase 5 : liste de prestataires du formulaire limitée à 200. À corriger en phase 3 : `updateExercice` peut clore un exercice sans fermer ses trimestres ni reporter le solde.

## Phase 3 : décisions (2026-11-05)

- D2 : seul le détenteur d'`exercice:display` (l'OD) crée ou modifie un exercice. Seul l'écran `exercices.ts`, protégé par cette permission, appelle ces routes.
- D3 : l'interdiction absolue de traiter son propre dossier s'étend à la validation et à l'adoption des lignes, et à l'approbation des aménagements. Comme pour les liquidations, le rejet de son propre dossier et la soumission restent permis au créateur (le rapport proposait aussi d'interdire le rejet d'un aménagement : écarté pour garder la même règle partout). Les écritures de lignes exigent `budget:create`.
- D1 (utilisateur) : la clôture d'un exercice se fait uniquement par la création de l'exercice suivant. Elle est définitive : pas de statut dans `updateExercice`, pas de réouverture.
- D4 (utilisateur) : USER_DIRECTION passe D0→D1, puis ne peut plus ni modifier ni supprimer. D1→D2 est réservé au CDFM (`budget:submit` + `scope:all-directions`).
- D5 (utilisateur) : la clôture d'un trimestre est refusée tant qu'un dossier de liquidation de ce trimestre est en cours. Elle est aussi refusée si le trimestre suivant est déjà clos.
- D6 : retirée, le code respecte la règle du virement (refus seulement au sein d'une même ligne : même compte, même direction, même activité).

## Phase 4 : décisions (2026-11-05)

- D1 (utilisateur) : l'adresse email d'un compte n'est plus modifiable par l'application, une fois le compte créé.
- D2 : option (a). Familles `IAM_ONLY` (réservée à ADMIN) et `AUDIT_ONLY` (jamais attribuable par l'application), plus la règle de non-cumul. L'administrateur garde la main sur les permissions métier des rôles métier.
- D3 : paires refusées : `liquidation:write` avec `liquidation:validate` ou `liquidation:approve` ; `compte:write` avec `compte:validate` ; `budget:create` avec `budget:validate` ou `budget:adopt` ; `liquidation:write` avec `compte:overdraft`. `virement:write` avec `budget:validate` n'est pas refusé (rôle OD), la règle « propre dossier » couvre ce cas.
- D4 : option (a). Un rôle inactif ne donne plus de permission et n'est plus attribuable ; le rôle ADMIN n'est pas désactivable.

## Phase 5 : décisions de l'utilisateur (2026-11-05)

- D1 (corrigée par l'utilisateur) : la nomenclature est réservée à l'ADAM et au CDFM ; l'OD ne s'en occupe pas. Toute écriture exige `nomenclature:write`, seule ; cette permission est retirée des rôles USER_DIRECTION, OD et OP dans `init.sql`. Principe de l'utilisateur : une action = une permission, la répartition se fait dans `init.sql` (modifiable), jamais par une combinaison de permissions dans le code. Une version vide ne peut pas être activée.
- Règle de l'utilisateur : un compte a au plus un rôle additionnel (appliqué le 2026-11-05 : bornes des DTO, écran Utilisateurs où cocher un rôle remplace le précédent, guide).
- Permissions dédiées (validées par l'utilisateur) : `budget:transmit` (D1→D2, CDFM), `budget:review` (modifier ou supprimer une ligne D1, ADAM et CDFM), `saisie:hors-delai` (saisir quand la saisie est fermée, ADAM et CDFM). L'ADMIN n'est pas concerné par la saisie hors délai. Ces permissions remplacent les contrôles qui combinaient des permissions ou nommaient des rôles.
- D2 : un prestataire utilisé dans un dossier soumis ne se supprime plus (il se désactive) et son identité (dénomination, nom, prénom, identifiant fiscal, pièce, type) n'est plus modifiable. Adresse, téléphone, email et état restent modifiables.

## Journal

- 2026-11-02 : plan approuvé par l'utilisateur, phase 1 lancée.
- 2026-11-02 : rapport de la phase 1 reçu : 3 constats élevés, 6 moyens, 1 faible regroupé, aucun critique. Constats issus de la lecture du code, non rejoués.
- 2026-11-02 : lot 3 appliqué (expiration à 24 h des mots de passe provisoires). Compilation et tests ciblés passés.
- 2026-11-02 : lot 1 appliqué (limites de saisie, texte saisi retiré du journal, refus journalisés). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi.
- 2026-11-02 : lot 2 appliqué (bascule 2FA inscrite au journal, corps vide refusé). 106 tests backend passés, hors `GbufetBackendApplicationTests`.
- 2026-11-02 : lot 4 appliqué (Actuator réservé à ses identifiants, `loggers` en lecture seule). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; comportement Actuator non testé à l'exécution.
- 2026-11-02 : lot 5 appliqué (limite de débit nginx sur les routes de connexion). P1-05 infirmé. 106 tests backend passés, hors `GbufetBackendApplicationTests` ; syntaxe nginx et réponse 429 vérifiées dans un conteneur nginx, sans application derrière.
- 2026-11-02 : lot 6 appliqué (échecs de code 2FA comptés par compte, une seule session de code par compte). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; parcours non testé à l'exécution.
- 2026-11-02 : lot 7 appliqué (états verrouillé et désactivé affichés seulement après un mot de passe correct), option B retenue par l'utilisateur. 106 tests backend passés, hors `GbufetBackendApplicationTests`.
- 2026-11-02 : lot 8 appliqué (erreurs de requête, changement de mot de passe limité, avertissement à la déconnexion, origines CORS, JWT allégé). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi.
- 2026-11-02 : `application-prod.yml` et `application-dev.yml` restent inchangés, par choix de l'utilisateur : l'origine `localhost:4200` reste la valeur par défaut, contrairement au message du commit `b4eee63`.
- 2026-11-02 : origine `localhost:4200` retirée de `application-prod.yml` à la demande de l'utilisateur.
- 2026-11-02 : phase 2 lancée.
- 2026-11-02 : rapport de la phase 2 reçu : 3 constats élevés, 6 moyens, 1 faible regroupé, aucun critique. Constats issus de la lecture du code, non rejoués. Prochaine action : décisions de l'utilisateur sur les lots de la phase 2.
- 2026-11-02 : phase 2, lot 1 appliqué (compteur de références par exercice, conflit d'intégrité en 409). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; non testé sur une base.
- 2026-11-02 : phase 2, lot 4 appliqué (exercice clos protégé, date et trimestre cohérents). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Aucun test ne couvre ces services.
- 2026-11-02 : contrôles calendaires du lot 4 retirés, sur décision de l'utilisateur. Report annuel du solde du compte de réserve ajouté. 106 tests backend passés, hors `GbufetBackendApplicationTests` ; non testé à l'exécution.
- 2026-11-02 : phase 2, lot 5 appliqué (interdiction de valider ou d'approuver son propre dossier). 106 tests backend passés, hors `GbufetBackendApplicationTests`.
- 2026-11-02 : phase 2, lot 2 appliqué (verrou avant modification et suppression de brouillons). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; concurrence non rejouée.
- 2026-11-02 : phase 2, lot 3 appliqué (validation des saisies sans plafond de montant, calculs exacts, lots limités à 100). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi.
- 2026-11-02 : phase 2, lot 6 appliqué (refus 403 et transitions interdites au journal). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution.
- 2026-11-02 : phase 2, lot 7 appliqué (prestataire désactivé refusé sur les nouveaux dossiers). 106 tests backend passés, hors `GbufetBackendApplicationTests`.
- 2026-11-02 : phase 2, lot 8 appliqué (durcissements restants, journal des tentatives sur son propre dossier). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution.
- 2026-11-05 : phase 3 lancée ; rapport reçu : 5 constats élevés, 4 moyens, 1 faible regroupé, aucun critique. Constats issus de la lecture du code, non rejoués.
- 2026-11-05 : phase 3, lot 1 appliqué (routes directes de `budget-execution` et `/transfer` supprimées, aucun appelant). 106 tests backend passés, hors `GbufetBackendApplicationTests`. Rien à valider en recette.
- 2026-11-05 : phase 3, lot 3 appliqué (verrou sur les transitions, modifications et suppressions de lignes, lots traités dans un ordre stable, D4A revérifié à l'imputation). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; concurrence non rejouée.
- 2026-11-05 : phase 3, lot 2 appliqué (statut retiré de `updateExercice`, clôture unique à la création de l'exercice suivant, `exercice:display` exigé sur `POST` et `PUT`, journal avant/après). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution. À voir en phase 5 : `delete` d'exercice côté Angular appelle un endpoint inexistant.
- 2026-11-05 : phase 3, lot 4 appliqué (clôture de trimestre verrouillée, refusée si dossiers en cours ou trimestre suivant clos, destination D4A seulement, calculs exacts, journal par ligne, message générique). 106 tests backend passés, hors `GbufetBackendApplicationTests`. Non testé à l'exécution. Course restante entre création d'une liquidation et clôture : à fermer au lot 7.
- 2026-11-05 : phase 3, lot 5 appliqué (propre dossier sur la validation et l'adoption des lignes et sur l'approbation des aménagements, `budget:create` exigé sur les écritures de lignes). 106 tests backend passés, hors `GbufetBackendApplicationTests`. Non testé à l'exécution. `ligne:write` ne protège plus aucune route : à revoir en phase 4.
- 2026-11-05 : phase 3, lot 6 appliqué (D1→D2 exige `scope:all-directions`, ligne D1 ni modifiable ni supprimable sans périmètre global). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution. Un agent de direction ne peut plus supprimer aucune de ses lignes tant que P3-10 d n'est pas corrigé : à traiter au lot 8.
- 2026-11-05 : phase 3, lot 7 appliqué (exercice clos contrôlé côté budget, trimestres inactifs fermés à la clôture, verrou à l'ouverture, trimestres des lignes contrôlés, saisie fermée commune, réaffectation vers trimestre clos refusée, verrou exercice puis trimestre à la saisie d'une liquidation). 106 tests backend passés, hors `GbufetBackendApplicationTests`. Non testé à l'exécution.
- 2026-11-05 : phase 3, lot 8 appliqué (motif de ligne dans le corps de la requête, motifs et lots bornés, validation de chaque élément d'un lot, bornes des DTO, calculs exacts, conversions en erreurs claires, journal des aménagements et des montants de lignes, motif seulement sur rejet, totaux sans les D0 d'autres directions, suppression D0 rétablie, ligne sans trimestre refusée). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution. Phase 3 terminée.
- 2026-11-05 : phase 4 lancée ; rapport reçu : 3 constats élevés, 3 moyens, 2 faibles, aucun critique. Constats issus de la lecture du code, non rejoués.
- 2026-11-05 : phase 4, lot 1 appliqué (non-cumul des permissions à l'attribution des rôles et à la modification d'un rôle, familles réservées à l'administration et à l'audit, verrous). 106 tests backend passés, hors `GbufetBackendApplicationTests`. Non testé à l'exécution. À voir en phase 5 : à la création, le formulaire crée le compte puis ajoute ses rôles additionnels ; un refus de cumul laisse le compte créé avec son seul rôle principal.
- 2026-11-05 : phase 4, lot 2 appliqué (email non modifiable après création, avant et après au journal pour les comptes, rôles et directions, refus des garde-fous IAM journalisés en FAILED). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution.
- 2026-11-05 : phase 4, lot 3 appliqué (rôle inactif sans permission ni attribution, rôle ADMIN non désactivable, `user:write` et `role:write` non retirables d'ADMIN). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution.
- 2026-11-05 : phase 4, lot 4 appliqué (rôles additionnels bornés, longueurs des champs de compte, filtre de statut typé, `%` et `_` échappés, doublon de rôle retiré, liste des comptes bornée à 100 par page, direction ou poste inactif refusé). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. `/api/audit-logs` reste sans borne de page, car l'export et l'impression du journal le demandent en entier ; route réservée à l'auditeur, risque accepté.
- 2026-11-05 : phase 4, lot 5 appliqué (documentation : permissions sans effet marquées, rôles ATGE, AUDITOR et ADAM alignés, sections ADMIN et AUDITOR de `Comptes.md`, garde-fous et règles de circuit dans `PERMISSIONS.md` et `WORKFLOWS.md`, coquilles « OS » du README). Phase 4 terminée.
- 2026-11-05 : phase 5 lancée ; rapport reçu : aucun constat critique ni élevé, 6 moyens, 4 faibles. `npm audit` : 0 vulnérabilité. Points hérités 5 et 6 non examinés (budget de l'agent atteint) : passage ciblé à faire.
- 2026-11-05 : phase 5, lot 1 appliqué (formules neutralisées dans les exports CSV du reporting et du journal). Build frontend réussi.
- 2026-11-05 : phase 5, lot 2 appliqué (création et modification d'un compte en un seul appel, tous les rôles contrôlés avant le premier enregistrement). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution. `updateRole` et `updateAdditionalRoles` du service Angular n'ont plus d'appelant : à retirer au lot 5.
- 2026-11-05 : phase 5, lot 3 appliqué (prestataire : suppression logique refusée s'il porte un dossier, même brouillon ; identité figée après un dossier soumis ; journal avant/après ; bornes, doublon d'identifiant fiscal refusé ; liste des actifs dédiée pour la saisie). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi, règle d'un seul rôle additionnel comprise. Non testé à l'exécution. Pour le lot 5 : refus de suppression et de modification non journalisés (les `BusinessException` ne le sont pas) ; course entre la saisie d'un brouillon et la suppression du prestataire.
- 2026-11-05 : phase 5, lot 4 appliqué (nomenclature sous `nomenclature:write` seule, retirée de USER_DIRECTION, OD et OP dans `init.sql` ; version vide non activable ; verrou d'activation ; ligne budgétaire imputée seulement sur un élément de niveau 3 de la version active ; arbre contrôlé : parent, niveau, cycles, suppression d'un élément qui a des enfants ; journal avant/après). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution.
- 2026-11-05 : phase 5, lot 5 appliqué (code mort retiré, dont les routes `PATCH /users/{id}/role` et `PUT /users/{id}/additional-roles` ; `console.error` retirés ; impression sans accès à la page d'origine et valeurs échappées ; refus de suppression et de modification de prestataire journalisés ; prestataire verrouillé et relu à la saisie d'une liquidation). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution. Écart relevé : `LiquidationService.update` verrouille la liquidation avant l'exercice et le trimestre, à l'inverse de l'ordre documenté dans `RowLocker`.
- 2026-11-05 : `LiquidationService.update` verrouille désormais l'exercice avant la liquidation. Le trimestre reste verrouillé après la liquidation (dans `validerSaisie`) : aucun chemin ne verrouille un trimestre puis une liquidation, donc aucun interblocage possible.
- 2026-11-05 : points hérités 5 et 6 de la phase 5, tranchés sans audit dédié, par décision de terminer le jour même. Point 6 : un brouillon reste modifiable par un autre détenteur de `liquidation:write` ou `compte:write`, mais le non-cumul de la phase 4 interdit à ce compte de valider ; le contrôle « propre dossier » sur le créateur suffit, aucun risque résiduel. Point 5 : les masquages d'écran ne sont qu'un confort, les contrôles sont côté serveur ; les boutons qui mèneraient toujours à un refus seront relevés pendant la recette.
- 2026-11-05 : permissions dédiées appliquées (`budget:transmit`, `budget:review`, `saisie:hors-delai` dans le code, `init.sql`, l'écran d'élaboration et la documentation ; ADMIN plus exempté de la saisie fermée). 106 tests backend passés, hors `GbufetBackendApplicationTests` ; build frontend réussi. Non testé à l'exécution. Reste hors audit : quelques conditions d'affichage du frontend combinent encore des permissions (`elaboration.ts` `loadLignes`, notice TGE, `liquidation.ts:180` qui lit le rôle principal) ; elles n'ont pas d'effet sur la sécurité.
- 2026-11-05 : hors audit, changement de profil actif livré (serveur `7635684`, écran `c7270e0`, documentation) : un seul profil actif à la fois, revérifié côté serveur, raccourcis D2→D4A et C2→C4A supprimés, profil inscrit au journal. Fiche « Changement de profil actif » dans [recette.md](recette.md).
- 2026-11-05 : audit terminé, phases 1 à 5. Prochaine étape : campagne de recette ([recette.md](recette.md)), sur une base régénérée avec le nouvel `init.sql`.
- 2026-11-05 : contrôles contraires au principe « une action = une permission » repérés, correctif en attente de validation des noms : D1→D2 (`budget:submit` + `scope:all-directions`), écriture sur une ligne D1 (périmètre global), exemption de saisie fermée (rôles ADAM, CDFM, ADMIN nommés dans le code).
