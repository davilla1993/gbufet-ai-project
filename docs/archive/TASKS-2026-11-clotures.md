# Chantier terminé : clôtures à plusieurs visas (novembre 2026)

> Archivé le 2026-11-18. Recette : [../audit/recette.md](../audit/recette.md).


### Pourquoi

Aujourd'hui l'OD ouvre et clôture seul les trimestres, et la clôture d'un exercice se déclenche en créant le suivant. Une erreur de manipulation est définitive. Le chantier ajoute des visas préalables : l'OD garde l'ouverture et la clôture définitive, mais ne peut clôturer qu'après le visa des responsables concernés.

### Décisions (utilisateur, 2026-11-15)

| # | Décision |
|---|---|
| D1 | **Trimestre** : visa du CDFM seul, puis clôture par l'OD. Le compte Fonds d'Équipement n'est pas concerné (solde annuel). |
| D2 | **Exercice** : visa du CDFM et visa du TGE (pas du CDCF), puis clôture par l'OD. |
| D3 | **Tout doit être vidé avant** : un dossier encore en cours (ligne budgétaire, liquidation, aménagement, opération du compte) fait refuser le visa et la clôture. |
| D4 | Le visa est une **attestation** : il ne gèle pas la saisie. La clôture recontrôle les dossiers en cours au moment où l'OD la prononce. |
| D5 | La clôture d'un exercice devient une **action explicite**, séparée de la création de l'exercice suivant. |
| D6 | L'OD reste seul à **ouvrir** un trimestre ou un exercice. |

### Règles détaillées

**Dossier en cours** (fait refuser visa et clôture) :

| Objet | Statuts « en cours » | Trimestre | Exercice |
|---|---|---|---|
| Ligne budgétaire | D0, D1, D2, D3A | lignes rattachées au trimestre | toutes |
| Liquidation | C1, C2, C3A, C4T | liquidations du trimestre | toutes |
| Aménagement | en attente de l'OD | source ou cible rattachée au trimestre | tous |
| Opération du compte | FR1, FR2 | non concerné | toutes |

**Clôture d'un trimestre** : visa du CDFM présent, aucun dossier en cours, trimestre suivant non clôturé (règle existante). Le report des reliquats ne change pas.

**Clôture d'un exercice** : visa du CDFM et visa du TGE présents, aucun dossier en cours, aucun trimestre ouvert.

**Visa** : posé par son titulaire seulement si rien n'est en cours dans son périmètre (CDFM : lignes, liquidations, aménagements ; TGE : opérations du compte et dépassements en attente). Retirable par son auteur tant que la clôture n'est pas prononcée. Posé, retiré : tracé au journal d'audit.

### Hypothèses retenues (à corriger si besoin, elles ne touchent que les lots 3 et 4)

- **H1 — Un écran « Clôtures »** unique, visible du CDFM, du TGE et de l'OD : état des trimestres et de l'exercice, dossiers qui bloquent, visas, boutons selon le profil. L'onglet « Ouverture des trimestres » de l'écran d'aménagement y est déplacé. Raison : le TGE n'a accès ni à l'aménagement ni aux exercices.
- **H2 — Aucun trimestre ouvert** à la clôture de l'exercice : le trimestre en cours doit d'abord être clôturé normalement (visa, report). Les trimestres jamais ouverts sont clôturés d'office, comme aujourd'hui.
- **H3 — Création du suivant après la clôture** : créer un exercice est refusé tant qu'un autre est ouvert. Le solde du compte est reporté à la création du nouvel exercice, depuis le dernier exercice clos. Entre les deux, aucun exercice n'est ouvert.
- **H4 — Non-cumul** : un compte ne peut pas détenir à la fois un visa et la clôture (`cloture:visa-*` avec `trimestre:write` ou `exercice:display`).
- **H5 — Confirmation renforcée** : pour clôturer, l'OD retape le libellé (« T1 » ou l'année), avec le récapitulatif de ce qui sera reporté.

### Permissions

| Permission | Rôle | Effet |
|---|---|---|
| `cloture:read` (nouvelle) | CDFM, TGE, OD | Voir l'écran « Clôtures » |
| `cloture:visa-budget` (nouvelle) | CDFM | Poser ou retirer le visa d'un trimestre et le visa « budget » de l'exercice |
| `cloture:visa-compte` (nouvelle) | TGE | Poser ou retirer le visa « compte » de l'exercice |
| `trimestre:write` (existante) | OD | Ouvrir et clôturer un trimestre |
| `exercice:display` (existante) | OD | Créer, modifier et clôturer un exercice |

### Lots

| Lot | Contenu | État |
|---|---|---|
| 1 | **Socle serveur.** Entité et table des visas de clôture (cible trimestre ou exercice, nature budget ou compte, auteur, date ; un seul visa par cible et par nature). Service de comptage des dossiers en cours, par trimestre et par exercice. Nouvelles permissions : `init.sql`, script de mise à jour d'une base existante. Tests unitaires. | Fait |
| 2 | **Trimestre, côté serveur.** Poser et retirer le visa du CDFM. La clôture exige le visa et recompte tous les dossiers en cours (lignes et aménagements en plus des liquidations). Route d'état d'un trimestre (visa, dossiers qui bloquent). Un visa reste posé même si la clôture échoue : la clôture recontrôle tout. Tests. | Fait |
| 3 | **Exercice, côté serveur.** Route `clôturer l'exercice` (visas CDFM et TGE, rien en cours, aucun trimestre ouvert). La création d'un exercice ne clôture plus rien et est refusée si un exercice est ouvert ; le solde est reporté depuis le dernier exercice clos. Route d'état de l'exercice. Tests. | Fait |
| 4 | **Écran « Clôtures ».** Route, entrée de menu, permission. Trimestres : ouverture, visa, clôture, dossiers qui bloquent. Exercice : les deux visas, clôture. Confirmation renforcée. Retrait de l'onglet des trimestres de l'écran d'aménagement et de la clôture à la création dans l'écran des exercices. | Fait |
| 5 | **« À traiter », journal, documentation.** Cloche de l'OD : clôture possible une fois les visas posés. Journal : visa posé, visa retiré, clôture. `PERMISSIONS.md`, `Comptes.md`, `WORKFLOWS.md`, `USER_GUIDE.md`, `CLAUDE.md`. Fiche de recette dans `audit/recette.md`. | Fait |
| 6 | **Recette** sur la base de dev (API puis écran) : refus sans visa, refus avec un dossier en cours, visa posé puis retiré, clôture d'un trimestre, clôture de l'exercice, création du suivant et report du solde. | Fait |

Chaque lot : tests du backend passés, `ng build` réussi, état mis à jour dans ce tableau.

### Suivi

- 2026-11-15 : chantier ouvert, décisions D1 à D6 prises, planning écrit.
- 2026-11-15 : lots 1 à 3 faits (serveur). 140 tests du backend passés, contexte de l'application démarré. Routes sous `/api/clotures` (visas) ; clôture de l'exercice sous `/api/exercices` depuis le 2026-11-18 ; module `cloture` (visas, comptage des dossiers en cours, contrôle de clôture).
- 2026-11-15 : lots 4 et 5 faits. Écran « Clôtures » (`features/cloture/`), onglet des trimestres retiré de l'aménagement, clôture retirée de la création d'exercice, « À traiter » de l'OD, documentation. `ng build` réussi. Reste la fiche de recette et le lot 6.
- 2026-11-15 : fiche de recette écrite dans `audit/recette.md` (« Clôtures à plusieurs visas »). Lot 6 en attente : le script des permissions n'a pas été appliqué à la base de dev et le backend n'a pas été redémarré.
- 2026-11-15 : lot 6 fait. Script des permissions appliqué par l'utilisateur, backend redémarré. Recette déroulée par l'API et à l'écran, clôtures définitives comprises (T1 et T2 2027, exercice 2027, création de 2028 avec report du solde) : conforme. Quatre défauts d'écran corrigés ensuite (lenteur, liste des exercices, bouton d'ouverture, ordre des exercices) ; 141 tests passés, `ng build` réussi. Reste à revérifier ces corrections après redémarrage du backend, et deux étapes non testées de la fiche (non-cumul dans « Rôles et accès », menu des autres comptes).
- 2026-11-15 : corrections d'écran revérifiées après redémarrage, étapes restantes de la fiche déroulées (non-cumul, menu des autres comptes, cloche de l'exercice). Guide utilisateur repris pour tous les changements du 14 et du 15/11. Chantier terminé.
- 2026-11-15 : revue de code et audit de sécurité du chantier (aucun constat bloquant ni critique). Corrections appliquées : verrou à la création d'un exercice et index unique sur l'exercice ouvert ; verrou de l'exercice aux créations de lignes, d'aménagements et d'opérations du compte et à la clôture d'un trimestre ; l'auteur d'un visa ne peut pas clôturer ; refus de visa et de clôture tracés au journal ; dossiers en cours comptés comme « tout statut non terminal » ; trimestre sans numéro refusé ; écran « Clôtures » protégé d'une réponse en retard ; modale de modification d'une liquidation cohérente si les trimestres ne se chargent pas. 144 tests passés. Route de clôture d'exercice déplacée vers `PATCH /api/exercices/{id}/cloturer` le 2026-11-18.
