# Recette manuelle — S5 (premier login et mot de passe)

> Changements non commités au démarrage de la recette (2026-10-21). Voir `docs/TASKS.md` (S5).
> Cocher chaque point au fur et à mesure ; noter toute anomalie avec le message d'erreur et l'extrait de log backend.

---

## 0. Démarrage

- [x] Backend redémarré et frontend rechargé (Ctrl+F5)
- [x] Les comptes existants se connectent comme avant (ils sont en `first_login=false`)

Appels directs à l'API : récupérer le token dans le navigateur (F12 → Application → Local Storage →
`gbufet_token`), puis dans Git Bash :

```bash
TOKEN=colle_ici_le_token
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8082/api/auth/change-password
```

---

## 1. Création d'un compte par l'admin

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 1.1 | admin | Créer un utilisateur avec un mot de passe de 7 caractères (ex. `Abcde1!`) | Refusé : « Min. 8 caractères, dont 1 majuscule… » | [x] |
| 1.2 | admin | Créer l'utilisateur avec un mot de passe conforme (ex. `Togo@2026`) | Compte créé | [x] |
| 1.3 | nouveau compte | Se connecter | Redirection immédiate vers « Définir mon mot de passe » | [x] |
| 1.4 | nouveau compte | Saisir l'URL `/dashboard` à la main | Retour sur « Définir mon mot de passe » | [x] |
| 1.5 | nouveau compte | Recharger la page (F5) puis cliquer vers un autre écran | Retour sur « Définir mon mot de passe » (avant S5, le rechargement permettait d'y échapper) | [x] |
| 1.6 | nouveau compte | Appel direct `GET /api/exercices` (curl ci-dessus) | **403**, `"code":"PASSWORD_CHANGE_REQUIRED"` | [x] |
| 1.7 | nouveau compte | Appel direct `PATCH /api/auth/change-password` | **403** `PASSWORD_CHANGE_REQUIRED` | [x] |
| 1.8 | nouveau compte | Définir un mot de passe identique au provisoire | Refusé : « Le nouveau mot de passe doit être différent de l'actuel. » | [x] |
| 1.9 | nouveau compte | Critères affichés pendant la saisie | « Min. 8 caractères », coches et force cohérentes | [x] |
| 1.10 | nouveau compte | Définir un mot de passe conforme | Accès au tableau de bord ; écrans accessibles selon le rôle | [x] |
| 1.11 | nouveau compte | Appel direct `POST /api/auth/set-password` (nouvel essai) | **400** « Votre mot de passe est déjà défini… » | [x] |

```bash
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
     -d '{"newPassword":"Test@2026"}' http://localhost:8082/api/auth/set-password
```

## 2. Réinitialisation par l'admin

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 2.1 | admin | Réinitialiser le mot de passe du compte de test | Mot de passe provisoire de 8 caractères, sans 0, O, 1, l ni I | [x] |
| 2.2 | compte de test | Se connecter avec le provisoire | Redirection vers « Définir mon mot de passe » ; mêmes blocages que 1.4 à 1.7 | [x] |
| 2.3 | compte de test | Définir un nouveau mot de passe | Accès normal | [x] |

## 3. Changement volontaire (menu « Changer mon mot de passe »)

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 3.1 | compte de test | Mot de passe actuel erroné | « Le mot de passe actuel est incorrect. » | [x] |
| 3.2 | compte de test | Nouveau = actuel | « Le nouveau mot de passe doit être différent de l'actuel. » | [x] |
| 3.3 | compte de test | Nouveau de 7 caractères | Refusé (critère « Min. 8 caractères » non coché) | [x] |
| 3.4 | compte de test | Nouveau conforme | Succès ; reconnexion avec le nouveau mot de passe OK | [x] |

## 4. Non-régression

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 4.1 | tout compte | Accès à un écran non autorisé par appel direct | 403 « Vous n'avez pas la permission… » (JSON inchangé, avec `timestamp` et `path`) | [x] |
| 4.2 | — | Appel sans token (`curl http://localhost:8082/api/exercices`) | 401 « Authentification requise… » | [x] |
| 4.3 | — | Double authentification activée (si testée) | Connexion avec code OTP inchangée ; puis redirection premier login si applicable | [x] |

## 5. Adresse email institutionnelle (ajout du 2026-10-21)

| # | Acteur | Action | Résultat attendu | OK |
|---|--------|--------|------------------|----|
| 5.1 | admin | Créer un compte avec `jean@gmail.com` | Refusé : « L'adresse doit se terminer par @tresorpublic.gouv.tg », bouton sans effet | [x] |
| 5.2 | admin | Créer un compte avec `jean.test@tresorpublic.gouv.tg` | Compte créé | [x] |
| 5.3 | admin | Modifier un compte existant en gmail sans toucher l'email | Refusé : l'adresse doit être remplacée par une adresse @tresorpublic.gouv.tg | [x] |
| 5.4 | admin | Remplacer cette adresse par une adresse @tresorpublic.gouv.tg | Modification acceptée | [x] |
| 5.5 | admin | Appel direct `POST /api/users` avec `"email":"x@tresorpublic.gouv.tg.evil.com"` | **400** « L'adresse email doit être une adresse du Trésor public… » | [x] |

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|


