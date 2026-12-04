# Recette manuelle — S4 (limitation des tentatives, verrouillage) + petites améliorations

> Changements non commités au démarrage de la recette (2026-10-23). Voir `docs/TASKS.md` (S4).
> **Recette terminée le 2026-10-26** — sections 1 à 3 validées, aucune anomalie.
> Backend redémarré (nouvelles colonnes créées au démarrage), frontend rechargé (Ctrl+F5).
> Réglages : 5 mots de passe faux → compte verrouillé 15 min ; 10 tentatives / 15 min par IP + identifiant.

---

## 1. Verrouillage du compte (écran de connexion)

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 1.1 | Compte de test : 4 mauvais mots de passe | « Nom d'utilisateur ou mot de passe incorrect. » à chaque fois | [x] |
| 1.2 | 5ᵉ mauvais mot de passe | Même message (le compte vient d'être verrouillé) | [x] |
| 1.3 | Bon mot de passe | Refusé : « Compte temporairement verrouillé… » | [x] |
| 1.4 | Déverrouiller (requête SQL ci-dessous), puis bon mot de passe | Connexion OK | [x] |
| 1.5 | Journal d'audit | `LOGIN_FAILED` ×5, `ACCOUNT_LOCKED`, `LOGIN_BLOCKED`, puis `LOGIN` | [x] |

```sql
-- pgAdmin : état du compte, puis déverrouillage
select username, failed_login_attempts, locked_until from users where username = 'colle_ici_l_identifiant';
update users set failed_login_attempts = 0, locked_until = null where username = 'colle_ici_l_identifiant';
```

## 2. Limitation des tentatives (console)

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 2.1 | 11 tentatives avec un identifiant **inconnu** (commande ci-dessous) | 10 × `HTTP 401`, puis `HTTP 429` « Trop de tentatives de connexion… » | [x] |
| 2.2 | Se connecter avec un autre compte depuis le même poste | Connexion OK (la limite est par identifiant) | [x] |

```bash
for i in $(seq 1 11); do curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST -H "Content-Type: application/json" -d '{"username":"inconnu","password":"faux"}' http://localhost:8082/api/auth/login; done
```

## 3. Petites améliorations

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 3.1 | Une fois, lancer la requête ci-dessous (date de comptabilisation des opérations déjà validées) | — | [x] |
| 3.2 | Écran Relevé | Lecture de haut en bas : le solde « avant » de chaque ligne = solde « après » de la ligne du dessous | [x] |
| 3.3 | Valider un débit supérieur au solde (cas 3.4 de la recette D1) | Montants avec séparateurs : « Solde insuffisant (40 000 000 FCFA)… » | [x] |

```sql
-- pgAdmin : une seule fois, pour les opérations validées avant cette version
update operations_compte set date_comptabilisation = updated_at
where statut_code = 'FR3A' and date_comptabilisation is null;
```

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
