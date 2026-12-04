# Recette manuelle — S1 (séparation des rôles) & S2 (cloisonnement par direction)

> **Recette terminée le 2026-10-20 — sections 1 à 5 conformes**, en configuration « OD seul » puis
> « OD + OP » (délégation). Anomalies constatées et corrigées : voir le tableau en fin de document.
>
> Commits concernés : `e08029a` (S1), `2105b36` (S2). Voir `docs/TASKS.md`.
> Cocher chaque point au fur et à mesure ; noter toute anomalie avec le message d'erreur et l'extrait de log backend.

---

## 0. Démarrage

- [x] Le log backend contient `Permission scope:all-directions créée et attribuée aux rôles : [...]`
      avec ADAM, ADMIN, AUDITOR, CDCF, CDFM, OD, OP, TGE
      (absent si la permission existait déjà en base — normal aux démarrages suivants)
- [x] Les utilisateurs déjà connectés se reconnectent (le JWT côté frontend doit inclure la nouvelle permission ;
      côté serveur elle est effective immédiatement)

---

## 1. Circuit budget (C1)

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 1.1 | USER_DIRECTION | Créer une ligne | Statut D0 | [x] |
| 1.2 | USER_DIRECTION | Soumettre D0 → D1 | OK | [x] |
| 1.3 | USER_DIRECTION | Consulter l'élaboration | Ne voit **que** les lignes de sa direction | [x] |
| 1.4 | CDFM | Consulter l'élaboration | Voit **toutes** les directions | [x] |
| 1.5 | CDFM | Soumettre D1 → D2 | OK | [x] |
| 1.6 | OD | Viser D2 → D3A | OK | [x] |
| 1.7 | OD | Rejeter une ligne D2 avec motif | Statut D3B, motif affiché | [x] |
| 1.8 | OP | Adopter D3A → D4A | OK (**point sensible** : passait par `ligne:write` avant S1) | [x] |
| 1.9 | OP | Rejeter une ligne D3A avec motif | Statut D4B | [x] |

---

## 2. Circuit liquidations (C3)

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 2.1 | CDFM | Créer une liquidation sur une ligne D4A | Statut C1 | [x] |
| 2.2 | CDFM | Soumettre C1 → C2 | OK | [x] |
| 2.3 | CDFM | Tenter de viser / approuver | Aucun bouton ; si appel direct → 403 | [x] |
| 2.4 | OD | Viser C2 → C3A | OK | [x] |
| 2.5 | OD | Raccourci C2 → C4A (délégation : l'OD a `liquidation:approve` en base) | OK | [x] |
| 2.6 | OD | Rejeter C2 → C3B avec motif | OK | [x] |
| 2.7 | OP | Approuver C3A → C4A | OK | [x] |
| 2.8 | — | Après 2.5 / 2.7 | `montantExecute` de la ligne augmenté **et** débit sur le compte réserve | [x] |
| 2.9 | OP | Rejeter C3A → C4B avec motif | OK | [x] |

> ⚠️ En base, l'OD n'a pas `liquidation:read` : s'il ne voit pas la liste des liquidations,
> c'est préexistant à S1/S2 (pas une régression) — à corriger dans l'écran Rôles.

---

## 3. Cloisonnement (S2)

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 3.1 | USER_DIRECTION | Tableau de bord direction | Montants de sa seule direction | [x] |
| 3.2 | OD / OP | Élaboration, filtre « toutes directions » puis une direction précise | Les deux fonctionnent | [x] |
| 3.3 | Tout rôle | Modifier une ligne D2 ou plus en changeant sa direction | Refusé : 400 « Seules les lignes en brouillon (D0) ou saisies (D1) peuvent être modifiées » (contrôle plus large que le seul rattachement) ; hors périmètre de direction → 403 | [x] |
| 3.4 | ADMIN | Retirer `scope:all-directions` d'un rôle, redémarrer | La permission n'est **pas** réattribuée | [x] |

---

## 4. Dépassement du solde du compte de réserve (autorisation TGE)

> Au démarrage, le log backend contient `Statut de liquidation C4T créé` (et `C4R`) et
> `Permission compte:overdraft créée et attribuée aux rôles : [TGE]` (premier démarrage seulement).
> Le compte `tge` (mot de passe User@2026) est actif dans `data.sql` depuis le 2026-10-20 ; sur une base plus ancienne, l'activer depuis l'écran Utilisateurs.

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 4.1 | Approbateur | Approuver une liquidation dont le montant dépasse le solde du compte | Bandeau « … demande d'autorisation transmise au TGE » ; statut C4T « En attente d'autorisation du TGE » (onglet Validées) ; ni `montantExecute` ni solde modifiés | [x] |
| 4.2 | Approbateur | Approuver une liquidation couverte par le solde | C4A direct, débit normal | [x] |
| 4.3 | TGE | Compte Fonds d'Équipement | Encadré « Demandes d'autorisation de dépassement » avec solde après débit | [x] |
| 4.4 | TGE | Refuser sans motif | Bouton désactivé ; appel direct → 400 | [x] |
| 4.5 | TGE | Refuser avec motif | Liquidation en **C4R** « Rejetée par le TGE (dépassement refusé) » : onglet Rejetées (CDFM, OD, OP) badge rouge, motif « Dépassement refusé par le TGE : … » dans le détail (🔍) ; chez le TGE (sans accès aux liquidations) : encadré « Dépassements refusés » de l'écran Compte Fonds d'Équipement ; rien d'imputé | [x] |
| 4.6 | CDFM puis approbateur | Après crédit suffisant du compte, refaire la liquidation et l'approuver | C4A direct, débit normal | [x] |
| 4.7 | TGE | Autoriser un dépassement | C4A ; ligne imputée ; débit « … — dépassement autorisé par le TGE » ; solde négatif | [x] |
| 4.8 | OD / OP | Appel direct C4T → C4A | 403 (seul `compte:overdraft` le permet) | [x] |

> 2026-10-20 : le refus du TGE renvoyait d'abord en C3A, sans trace visible dans la liste. Il est désormais
> un rejet définitif (C4R), sur décision métier : tout rejet doit rester tracé ; la liquidation est refaite.

## 5. Délégation (dam = OD + rôle additionnel OP)

> Sections 1 à 4 passées en configuration « OD seul » le 2026-10-20. Remettre le rôle additionnel OP à `dam`
> (écran Utilisateurs), puis le reconnecter. Voir `docs/Comptes.md` (section « Compte dam »).

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 5.1 | dam | Viser une ligne D2 | D4A directement (raccourci validate + adopt) | [x] |
| 5.2 | dam | Rejeter une ligne D2 avec motif | D4B, motif visible | [x] |
| 5.3 | dam | Valider une liquidation C2 couverte par le solde | C4A directement ; ligne imputée, compte débité | [x] |
| 5.4 | dam | Rejeter une liquidation C2 avec motif | C4B, onglet Rejetées | [x] |
| 5.5 | dam | Valider une liquidation C2 au-delà du solde | C4T, bandeau persistant « … transmise au TGE » ; puis décision du TGE | [x] |
| 5.6 | pdg | Écrans Élaboration et Exécution | Plus aucune ligne en D3A ni liquidation en C3A à traiter (tout est tranché par dam) | [x] |

## Rappels

- Les refus S1/S2 renvoient un **403** → toast générique « Accès refusé » (le message précis n'est pas encore propagé, cf. TASKS.md S2).
- Un passage hors circuit (ex. C1 → C4A) renvoie un **400** « Changement de statut non autorisé ».

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
| 2026-10-20 | — | Création d'exercice impossible (500) | `Cannot map null into type boolean` (Jackson 3, `saisieOuverte` primitif) — DTO en `Boolean` ; statut préservé à la modification |
| 2026-10-20 | — | Formulaire de création d'exercice resté affiché après succès | Fermeture de la modale au succès |
| 2026-10-20 | 4.1 | Bandeau « … transmise au TGE » trop bref pour être lu | Bandeau persistant (fermeture manuelle) |
| 2026-10-20 | 4.4 | Bouton « Confirmer le refus » paraissait actif sans motif (il était désactivé, sans style) | Style `.btn:disabled` global |
| 2026-10-20 | 4.5 | Refus du TGE renvoyé en C3A sans trace visible ; le TGE n'en gardait aucune | Décision métier : rejet définitif C4R ; encadré « Dépassements refusés » côté TGE |
| 2026-10-20 | 4.7 | Mention « dépassement autorisé par le TGE » invisible (libellé tronqué au tableau de bord) | Badge « Dépassement autorisé TGE » (relevé et tableau de bord) |
| 2026-10-20 | 5.4 | Libellés C4B « Rejeté par l'OP » et D4B « Rejeté par l'Ordonnateur principal » faux en délégation (c'est l'OD qui rejette) | Corrigés : « Rejeté à l'approbation » / « Rejeté à l'adoption » (data.sql + base de recette) |
