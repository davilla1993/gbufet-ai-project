# Recette manuelle — S3 (durcissement de la double authentification)

> Changements non commités au démarrage de la recette (2026-10-21). Voir `docs/TASKS.md` (S3).
> Prérequis : MailHog lancé (http://localhost:8025), double authentification activée par l'admin,
> backend redémarré, frontend rechargé (Ctrl+F5). Compte de test avec une adresse @tresorpublic.gouv.tg.

---

## 1. Parcours nominal

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 1.1 | Se connecter (identifiant + mot de passe) | Écran « Double authentification » ; mail SIGEFE reçu dans MailHog | [x] |
| 1.2 | Saisir le bon code | Accès au tableau de bord | [x] |
| 1.3 | Journal d'audit (compte auditeur) | `LOGIN_STEP1` puis `LOGIN` « (double authentification) » ; plus de `2FA_VERIFIED` | [x] |

## 2. Essais incorrects

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 2.1 | Saisir un code faux | « Code incorrect. Il vous reste 4 essai(s). » | [x] |
| 2.2 | Encore trois codes faux | Le compteur descend : 3, 2, 1 | [x] |
| 2.3 | Cinquième code faux | « Trop d'essais incorrects. Veuillez vous reconnecter. » ; cases et boutons grisés, « Retour à la connexion » mis en avant | [x] |
| 2.4 | Via curl, nouvel essai avec le même `tempToken` | 400 `"code":"OTP_SESSION_CLOSED"` | [x] |
| 2.5 | Journal d'audit | 4 × `2FA_FAILED (WRONG_CODE)` + 1 × `2FA_FAILED (TOO_MANY_ATTEMPTS)`, statut FAILED | [x] |

Le `tempToken` s'obtient en se connectant par curl (un mail OTP part, c'est normal) :

```bash
curl -s -X POST -H "Content-Type: application/json" -d '{"username":"IDENTIFIANT","password":"MOT_DE_PASSE"}' http://localhost:8082/api/auth/login
# → {"requiresMfa":true,"tempToken":"…","maskedEmail":"…"} : copier la valeur de tempToken

TEMP=colle_ici_le_tempToken
for i in 1 2 3 4 5; do curl -s -X POST -H "Content-Type: application/json" -d "{\"tempToken\":\"$TEMP\",\"code\":\"000000\"}" http://localhost:8082/api/auth/verify-2fa; echo; done
# 2.4 : un essai de plus après la fermeture
curl -s -X POST -H "Content-Type: application/json" -d "{\"tempToken\":\"$TEMP\",\"code\":\"123456\"}" http://localhost:8082/api/auth/verify-2fa
```

## 3. Renvoi du code

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 3.1 | Se reconnecter : observer le bouton « Renvoyer le code » | Grisé avec compte à rebours « (60 s) », actif à 0 | [x] |
| 3.1b | Cliquer « Renvoyer le code » | « Un nouveau code a été envoyé » ; nouveau mail ; le bouton repart à 60 s | [x] |
| 3.1c | Attendre l'expiration d'un code (5 min) puis renvoyer | Renvoi accepté (avant S3 : « Session expirée ») | [x] |
| 3.2 | Saisir l'ancien code | Refusé (code incorrect) | [x] |
| 3.3 | Saisir le nouveau code | Accès au tableau de bord | [x] |
| 3.4 | Via curl, juste après une nouvelle connexion : renvoi | 400 « Veuillez patienter quelques instants… » | [x] |
| 3.5 | Via curl, même `tempToken` : relancer la commande toutes les 60 s ; au 4ᵉ renvoi | 400 « Nombre maximal de renvois atteint… », `"code":"OTP_SESSION_CLOSED"` | [x] |
| 3.6 | Via curl, `resend-otp` avec un corps vide `{}` | 400 (validation `tempToken`) | [x] |

```bash
# 3.4 et 3.5 : nouvelle connexion par curl (même commande login qu'en section 2), puis
TEMP=colle_ici_le_tempToken
curl -s -X POST -H "Content-Type: application/json" -d "{\"tempToken\":\"$TEMP\"}" http://localhost:8082/api/auth/resend-otp

# 3.6
curl -s -X POST -H "Content-Type: application/json" -d '{}' http://localhost:8082/api/auth/resend-otp
```

## 4. Non-régression

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 4.1 | Double authentification désactivée : se connecter | Connexion directe ; audit `LOGIN` | [x] |
| 4.2 | 2FA activée + compte neuf (premier login) | Code OTP, puis redirection vers « Définir mon mot de passe » | [x] |

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
