# Recette manuelle — Règles des aménagements budgétaires

> Changements non commités au démarrage de la recette (2026-10-23). Voir `docs/TASKS.md` (Lot 6).
> Backend redémarré, frontend rechargé (Ctrl+F5). Lignes en D4A.
> Une « ligne » = même compte + même direction + même activité ; ses enregistrements diffèrent par les trimestres.

---

## 1. Virement de crédit (écran Aménagements → Virements)

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 1.1 | Source 6231 « Formation », cible 2441 « Mobilier de bureau », même direction | Accepté, soumis à l'OD | [x] |
| 1.2 | Source 2131 direction A, cible 2131 direction B | Accepté | [x] |
| 1.3 | Source 2131 « Logiciel SODIGER », cible 2131 autre activité, même direction | Accepté | [x] |
| 1.4 | Choisir une source, ouvrir la liste des cibles | Les autres trimestres de la même ligne (même compte, direction, activité) **n'apparaissent pas** | [x] |
| 1.5 | Contourner l'écran : virement au sein d'une même ligne par l'API (commande ci-dessous) | 400 « Un virement de crédit ne peut pas se faire au sein d'une même ligne… utilisez la réaffectation trimestrielle. » | [x] |

```sql
-- pgAdmin : enregistrements d'une même ligne (même compte, direction, activité) en D4A
select l.public_id, n.code, d.code as direction, l.nom_activite from lignes_budgetaires l
join nomenclatures n on n.id = l.nomenclature_id join directions d on d.id = l.direction_id
join t_budget_status s on s.id = l.budget_status_id where s.code = 'D4A'
order by n.code, d.code, l.nom_activite;
```

```bash
TOKEN=colle_ici_le_token_du_CDFM
EX=colle_ici_le_public_id_de_l_exercice
SRC=colle_ici_le_public_id_source
CBL=colle_ici_le_public_id_cible
curl -s -w " HTTP %{http_code}\n" -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d "{\"type\":\"VIREMENT_CREDIT\",\"sourcePublicId\":\"$SRC\",\"ciblePublicId\":\"$CBL\",\"montant\":1000,\"exercicePublicId\":\"$EX\"}" http://localhost:8082/api/amenagements
```

## 2. Réaffectation trimestrielle (écran Aménagements → Intra-ligne)

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 2.1 | Même ligne, trimestre T1 → T3 | Accepté, soumis à l'OD | [x] |
| 2.2 | Contourner l'écran : même commande qu'en 1.5 avec `"type":"VIREMENT_INTRA_LIGNE"` et deux lignes d'**activités différentes** | 400 « Une réaffectation trimestrielle se fait au sein d'une même ligne… utilisez le virement de crédit. » | [x] |

## 3. Non-régression

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 3.1 | OD approuve un virement 1.1 et une réaffectation 2.1 | Montants source/cible mis à jour | [x] |

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
