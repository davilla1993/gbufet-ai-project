# TASKS — Chantiers en cours

> Mis à jour le 2026-11-19. Seuls les chantiers ouverts figurent ici.
> Historique : sprints d'octobre 2026 dans [archive/TASKS-2026-10.md](archive/TASKS-2026-10.md) ; clôtures à plusieurs visas dans [archive/TASKS-2026-11-clotures.md](archive/TASKS-2026-11-clotures.md) ; autres chantiers de novembre (audit de sécurité, profil actif, refonte SRP) dans l'historique git de ce fichier et dans [audit/SUIVI.md](audit/SUIVI.md).
> Fiches de recette : [audit/recette.md](audit/recette.md).

---

## Chantier « Retours des métiers » (présentation du 2026-11-19)

Plan approuvé le 2026-11-19. Codage à partir du 2026-11-20, un lot à la fois.

Rappels : une action = une permission (répartition dans `init.sql`) ; jamais de nom de rôle dans le code de contrôle ; pas de script de migration (la base est recréée depuis `init.sql`) ; tout rejet reste tracé et visible.

### Lot 1 — Relevé, rôle Fondé, export Excel (petit)

**1.1 Relevé du compte Fonds d'Équipement** (demande 5)
- [x] `releve-print.html` : titres « RELEVÉ DE COMPTE DU FONDS D'ÉQUIPEMENT », « FONDS D'ÉQUIPEMENT — OPÉRATIONS EN ATTENTE DE VALIDATION », « … — OPÉRATIONS REJETÉES ».
- [x] Signatures : supprimer « L'administrateur du compte (CDCF) », garder le seul TGE (ajuster la mise en page à une signature).
- [x] Textes visibles qui disent encore « compte de réserve » / « fonds de réserve » → « compte Fonds d'Équipement » (messages de `liquidation-regles.ts`, libellés d'écran). Les noms techniques (`CompteReserve`, commentaires) ne changent pas.

**1.2 Rôle FONDE** (demande 6)
- [x] `RoleName` : `FONDE("Fondé de pouvoir")`.
- [x] `mon-compte.ts` : libellé du rôle.
- [x] `init.sql` : rôle `FONDE`, mêmes permissions que `TGE`.
- [x] Vérifier les autres listes de libellés de rôles côté frontend (gestion des utilisateurs, en-tête).

**1.3 Export Excel des prévisions** (demande 4)
- [x] Bouton « Excel » à côté de l'impression sur l'écran *Saisie des lignes*, pour chacun des trois onglets (en attente, validées, rejetées), avec les filtres appliqués.
- [x] Même mécanisme que le reporting : CSV avec BOM, cellules passées par `shared/utils/csv.ts` (neutralisation des formules), `downloadTextFile`.
- [x] Colonnes : imputation (code et libellé), activité, direction, trimestres, quantité, prix unitaire, montant, statut, motif de rejet (onglet rejetées).
- [x] Construction du CSV dans une fonction pure à part (comme `reporting-export.ts`), pas dans le composant.

### Lot 2 — Soumission par le directeur (petit, demande 1)

- [x] `RoleName` et `mon-compte.ts` : `DIRECTEUR("Directeur de direction")`.
- [x] `init.sql` : `DIRECTEUR` = permissions de `REF` + `budget:submit` ; retirer `budget:submit` de `REF`.
- [x] Frontend : le bouton de soumission D0 → D1 suit déjà `budget:submit` ; vérifier qu'aucun écran ne suppose qu'un référent budgétaire peut soumettre (textes, bandeaux, cloche « À traiter » : les brouillons à soumettre doivent remonter au directeur).
- [x] Libellés : l'action D0 → D1 se présente comme une **soumission par le directeur**.

### Lot 3 — Historique des lignes budgétaires (moyen, demande 3)

À faire avant le lot 4 : la correction après rejet s'inscrit dans l'historique.

- [x] Entité `LigneBudgetaireHistorique` (table `lignes_budgetaires_historique`) : ligne, date, auteur (identifiant, nom), rôle actif de l'auteur, action, statut avant / après, libellé de l'activité, imputation (code), quantité, prix unitaire, montant, trimestres, justification, motif.
- [x] Actions enregistrées : création, modification, soumission (D0 → D1), transmission (D1 → D2), visa, adoption, rejet OD, rejet OP, correction après rejet (lot 4). Enregistrement dans la même transaction que l'action, par un service dédié appelé depuis `LigneBudgetaireService` (création, mise à jour, changements de statut unitaire et par lot).
- [x] Endpoint `GET /api/lignes-budgetaires/{publicId}/historique` : chaîne complète (lignes d'origine comprises, lot 4), ordre chronologique ; cloisonnement par direction comme la lecture de la ligne ; brouillons d'une autre direction toujours invisibles.
- [x] Permission dédiée `ligne:historique`, donnée dans `init.sql` à tous les rôles qui lisent les lignes (REF, DIRECTEUR, AFM, CDFM, OD, OP).
- [x] Frontend : bouton « Historique » sur chaque ligne (et dans la fenêtre de détail) ; fenêtre en forme de journal : date, auteur et rôle, action, valeurs, avec les écarts mis en évidence (ex. « 1 000 000 → 550 000 ») ; motif des rejets affiché.
- [x] Périmètre : élaboration (D0 → D4A / rejets). Les aménagements après adoption restent sur leur écran.

### Lot 4 — Correction d'une ligne rejetée (moyen, demande 2)

- [x] Historique : action « correction après rejet » (`ActionLigne`) et chaîne des lignes d'origine dans `LigneHistoriqueService.chaine()` (préparés au lot 3).
- [x] Permission dédiée `budget:corriger-rejet` (AFM, CDFM dans `init.sql`).
- [x] `LigneBudgetaire` : référence à la ligne d'origine (`ligneOrigine`) ; une ligne rejetée sait si elle a été corrigée.
- [x] Endpoint de correction : à partir d'une ligne D3B ou D4B, crée une **nouvelle ligne au statut D1** avec les valeurs saisies, rattachée à la même direction et au même exercice, liée à la ligne d'origine. Contrôles : exercice ouvert, ligne bien rejetée, **une seule correction par ligne rejetée** (verrou sur la ligne d'origine), mêmes règles de saisie que la création (imputation active de niveau 3, trimestres, montant).
- [x] La ligne rejetée garde son statut et son motif ; historique : « Corrigée par … » sur l'ancienne, « Correction de la ligne rejetée … » sur la nouvelle.
- [x] Frontend : dans l'onglet « Instances rejetées », clic sur la ligne (ou bouton « Corriger ») → fenêtre de modification pré-remplie ; à l'enregistrement, message « Ligne corrigée, à soumettre de nouveau » ; la ligne rejetée affiche « Corrigée » avec un lien vers la nouvelle et n'est plus corrigeable.

### Lot 5 — Documentation et formation (petit)

- [x] `USER_GUIDE.md` : rôle Directeur et soumission (§1.1, §4.1, §4.2), correction après rejet, historique d'une ligne, export Excel, relevé (titre, signature).
- [x] `formation/GUIDE_EXPLOITATION.md` : rôles DIRECTEUR et FONDE, permissions `ligne:historique` et `budget:corriger-rejet`.
- [x] `PERMISSIONS.md`, `Comptes.md`, `WORKFLOWS.md` (circuit C1 : D0 → D1 par le directeur ; correction après rejet), `CLAUDE.md` (tableau des rôles).
- [x] `formation/FICHE_CREATION_COMPTE.docx` : rôles « Directeur de direction » et « Fondé de pouvoir ».
- [x] `formation/PLAN_FORMATION.md` : directeurs présents le J1 (plénière et soumission des prévisions) ; 13 comptes de plus à créer en séance.

### Hors chantier — demande 7 (clôture de l'exercice)

Déjà en place : à la création d'un nouvel exercice, seul le solde du compte Fonds d'Équipement est reporté (`ReportSoldeService`) ; lignes, trimestres et liquidations repartent de zéro, aucun reliquat n'est reporté depuis le T4. Nomenclature et prestataires restent (référentiels). À confirmer avec les métiers : le report de reliquat **entre trimestres** d'un même exercice est une autre règle, inchangée.
