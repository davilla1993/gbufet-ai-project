# Recette manuelle — D1 (concurrence sur soldes et crédits, validations en lot)

> Changements non commités au démarrage de la recette (2026-10-22). Voir `docs/TASKS.md` (D1).
> Backend redémarré, frontend rechargé (Ctrl+F5).
> Le token se copie depuis F12 → Application → Local Storage → `gbufet_token` (compte connecté dans le navigateur).
> Approbateur = compte `dam` (rôles OD + OP, délégation en cours).
> Les identifiants (`public_id`) se lisent en base (pgAdmin), requêtes fournies sous chaque section.

---

## 1. Double approbation d'une liquidation (double-clic, deux onglets)

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 1.1 | approbateur | Noter le solde du compte réserve et l'exécuté de la ligne de la liquidation (C3A) | — | [x] |
| 1.2 | approbateur | Lancer deux approbations **simultanées** de la même liquidation (commande ci-dessous) | Une réponse 200 (statut C4A), l'autre 400 (changement de statut refusé : la liquidation est déjà en C4A) | [x] |
| 1.3 | approbateur | Relevé du compte réserve | **Un seul** débit pour cette liquidation ; solde diminué une seule fois | [x] |
| 1.4 | approbateur | Ligne budgétaire | Exécuté augmenté une seule fois | [x] |

```sql
-- pgAdmin : liquidations en attente d'approbation
select l.public_id, l.reference, l.montant from liquidations l
join t_liquidation_statuts s on s.id = l.liquidation_statut_id where s.code = 'C3A';
```

```bash
TOKEN=colle_ici_le_token_de_dam
LIQ=colle_ici_le_public_id
for i in 1 2; do curl -s -X PATCH -H "Authorization: Bearer $TOKEN" "http://localhost:8082/api/liquidations/$LIQ/statut?statut=C4A" & done; wait; echo
```

## 2. Validation simultanée d'opérations du compte réserve

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 2.1 | CDCF | Saisir et soumettre deux opérations (ex. crédit 1 000 000 et crédit 500 000) | Statut FR2 | [x] |
| 2.2 | TGE | Valider les deux **en même temps**, chacune par son propre appel (commande ci-dessous) | Deux réponses 200 | [x] |
| 2.3 | TGE | Relevé | Solde final = solde initial + 1 500 000 (avant D1, un des deux crédits pouvait être perdu) ; soldes avant/après enchaînés | [x] |

```sql
-- pgAdmin : opérations en attente de validation
select public_id, libelle, montant, type_operation from operations_compte where statut_code = 'FR2';
```

```bash
TOKEN=colle_ici_le_token_du_TGE
OP1=colle_ici_le_public_id_1
OP2=colle_ici_le_public_id_2
for op in $OP1 $OP2; do curl -s -w " HTTP %{http_code}\n" -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d "[\"$op\"]" http://localhost:8082/api/compte-reserve/operations/validate & done; wait; echo
```

## 3. Validation en lot « tout ou rien »

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 3.1a | CDFM | Écran Élaboration : cocher les lignes D1 dont une à montant 0 | Bouton « Soumettre » désactivé, message « Action bloquée … montant nul » (garde-fou écran existant) | [x] |
| 3.1b | CDFM | Contourner l'écran : soumettre le même lot par l'API (commande ci-dessous) | 400 « Ligne <code> — <activité> : … Aucun élément de la sélection n'a été traité. » ; relancer la requête SQL : **toutes** les lignes encore en D1 | [x] |
| 3.2 | CDFM | Retirer la ligne fautive, revalider | Toutes les lignes passent | [x] |
| 3.3 | acteur liquidation | Écran Liquidations : lot contenant une liquidation au mauvais statut | Message « Liquidation <référence> : … Aucun élément… » ; aucune liquidation modifiée | [x] |
| 3.4 | TGE | Écran Relevé : valider en lot deux débits dont le second dépasse le solde | Message « Opération « <libellé> » : Solde insuffisant… Aucun élément… » ; le premier débit n'est **pas** validé non plus | [x] |

```sql
-- pgAdmin : lignes en D1 (la ligne à 0 en dernier) + lot JSON prêt à coller dans IDS
select l.public_id, l.montant_previsionnel from lignes_budgetaires l
join t_budget_status s on s.id = l.budget_status_id where s.code = 'D1'
order by l.montant_previsionnel desc;

select '[' || string_agg('"' || l.public_id || '"', ',' order by l.montant_previsionnel desc) || ']'
from lignes_budgetaires l join t_budget_status s on s.id = l.budget_status_id where s.code = 'D1';
```

```bash
TOKEN=colle_ici_le_token_du_CDFM
IDS='colle_ici_le_lot_json'
curl -s -w " HTTP %{http_code}\n" -X PATCH -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d "$IDS" "http://localhost:8082/api/lignes-budgetaires/bulk-statut?statut=D2"
```

## 4. Non-régression

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 4.1 | approbateur | Approbation normale d'une liquidation (un clic) | C4A, débit au relevé, exécuté de la ligne mis à jour | [x] |
| 4.2 | approbateur | Approbation au-delà du solde | C4T « En attente d'autorisation du TGE » (inchangé) | [x] |
| 4.3 | TGE | Autoriser un dépassement | C4A, solde négatif (inchangé) | [x] |
| 4.4 | OD | Approuver un aménagement (virement de crédit) | Montants source/cible mis à jour une seule fois | [x] |

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
