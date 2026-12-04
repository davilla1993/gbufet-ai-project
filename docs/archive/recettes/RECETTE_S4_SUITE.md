# Recette manuelle — Suite S4 (IP d'audit, déverrouillage par l'admin)

> Changements non commités au démarrage de la recette (2026-10-26). Voir `docs/TASKS.md` (S4).
> **Recette terminée le 2026-10-26** — sections 1 et 2 validées, aucune anomalie.
> Backend redémarré (nouvelle configuration Tomcat), frontend rechargé (Ctrl+F5).

---

## 1. Adresse IP du journal d'audit

Un seul poste : on simule les deux situations en changeant le proxy de confiance au démarrage du backend.
La commande envoie une fausse adresse `1.2.3.4` dans l'en-tête `X-Forwarded-For`.

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 1.1 | **Poste = simple client.** Arrêter le backend, ajouter la variable d'environnement `TRUSTED_PROXIES=192.0.2.1/32` (proxy fictif) dans la configuration de lancement IntelliJ (*Run → Edit Configurations… → Environment variables*), redémarrer, puis lancer la commande ci-dessous | `HTTP 401` | [x] |
| 1.2 | Journal d'audit, dernière ligne `LOGIN_FAILED` (`inconnu-ip`) | Colonne IP = `127.0.0.1`, **pas** `1.2.3.4` : l'en-tête forgé est ignoré | [x] |
| 1.3 | **Poste = proxy de confiance.** Arrêter le backend, **retirer** la variable `TRUSTED_PROXIES`, redémarrer, relancer la même commande | `HTTP 401` ; dans le journal, IP = `1.2.3.4` (comme nginx transmettant l'adresse réelle de l'agent) | [x] |
| 1.4 | Se connecter normalement depuis le navigateur, puis Journal d'audit, ligne `LOGIN` | IP renseignée (`127.0.0.1` ou `0:0:0:0:0:0:0:1`) | [x] |

```bash
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST -H "Content-Type: application/json" -H "X-Forwarded-For: 1.2.3.4" -d '{"username":"inconnu-ip","password":"faux"}' http://127.0.0.1:8082/api/auth/login
```

> Ne pas oublier l'étape 1.3 : laissée en place, la variable `TRUSTED_PROXIES=192.0.2.1/32` est sans danger mais inutile.

## 2. Déverrouillage par l'administrateur

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 2.1 | Compte de test : 5 mauvais mots de passe | Compte verrouillé (comme 1.2 de `RECETTE_S4.md`) | [x] |
| 2.2 | `admin` : écran Utilisateurs | Ligne du compte : badge orange « Verrouillé jusqu'à HH:mm » (heure de fin = maintenant + 15 min) et bouton « Déverrouiller » | [x] |
| 2.3 | Autres comptes | Ni badge ni bouton « Déverrouiller » | [x] |
| 2.4 | Cliquer « Déverrouiller », puis « Annuler » | Rien ne change | [x] |
| 2.5 | Cliquer « Déverrouiller », puis confirmer | Message « Compte de … déverrouillé. » ; badge et bouton disparaissent | [x] |
| 2.6 | Compte de test : bon mot de passe | Connexion OK immédiatement | [x] |
| 2.7 | Journal d'audit | `ACCOUNT_UNLOCKED` (utilisateur `admin`), puis `LOGIN` du compte de test | [x] |
| 2.8 | Compte de test : 11 tentatives (5 faux pour verrouiller, puis 6 essais quelconques) → `HTTP 429` ou message « Trop de tentatives… » ; puis `admin` déverrouille | Connexion OK immédiatement (la limite de tentatives est aussi levée) | [x] |

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
