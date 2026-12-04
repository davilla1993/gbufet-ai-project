# Recette manuelle — S6 (révocation des sessions)

> Changements non commités au démarrage de la recette (2026-10-26). Voir `docs/TASKS.md` (S6).
> Au premier redémarrage, Hibernate ajoute la colonne `users.token_version` (0 pour tous). Les sessions ouvertes avant la mise à jour sont refusées : tout le monde doit se reconnecter une fois.

**Préparation :** redémarrer le backend, recharger le frontend (Ctrl+F5). Deux sessions sur le même PC : une fenêtre **normale** (admin) et une fenêtre de **navigation privée** (agent de test, par exemple `nimon`).

---

## Déjà vérifié avant la recette (base jetable `gbufet_s6_test`, supprimée ensuite)

| Cas | Résultat |
|-----|----------|
| Définition du mot de passe (premier login) | Nouveau jeton renvoyé ; l'ancien → 401 |
| Changement du mot de passe | Nouveau jeton renvoyé ; l'ancien → 401 |
| Déconnexion avec mot de passe provisoire | 204 ; le jeton → 401 ; audit `LOGOUT` |
| Changement de rôle par l'admin | Jeton de l'agent → 401 |
| Désactivation par l'admin | Jeton de l'agent → 401 (avant S6 : restait valable jusqu'à 24 h) |
| Réinitialisation du mot de passe par l'admin | Jeton de l'agent → 401 |
| Jeton malformé | 401 ; motif en DEBUG dans les logs |
| Tests backend | 112, aucun échec |
| Login : en-tête de réponse | `Set-Cookie: GBUFET_TOKEN=…; Path=/api; Max-Age=86400; HttpOnly; SameSite=Strict` ; aucun jeton dans le corps JSON |
| `/me` avec cookie / sans cookie / avec l'ancien en-tête `Authorization: Bearer` | 200 / 401 / 401 |
| Pré-requête CORS depuis `http://localhost:4200` | `Access-Control-Allow-Origin: http://localhost:4200`, `Access-Control-Allow-Credentials: true` |
| Durée du jeton | Cookie `Max-Age=21600` (6 h) |
| Logout | 204, cookie remplacé par un cookie vide expiré ; ancien jeton → 401 ; logout sans cookie → 204 |

## 0. Jeton dans un cookie HttpOnly

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 0.1 | Se connecter (admin), F12 → Application → **Local Storage** → `http://localhost:4200` | Plus de clé `gbufet_token` | [x] |
| 0.2 | F12 → Application → **Cookies** → `http://localhost:8082` | Cookie `GBUFET_TOKEN`, colonnes **HttpOnly** ✓ et **SameSite** `Strict` | [x] |
| 0.3 | F12 → Console : taper `document.cookie` | Ne contient pas `GBUFET_TOKEN` | [x] |
| 0.4 | Recharger la page (F5) sur un écran quelconque | On reste connecté sur le même écran, menus inchangés | [x] |
| 0.5 | Parcourir quelques écrans (tableau de bord, Élaboration, Liquidations, Utilisateurs) | Tout s'affiche normalement | [x] |
| 0.6 | F12 → Cookies : colonne **Expires** de `GBUFET_TOKEN` | Heure de connexion + 6 h | [x] |
| 0.7 | *(facultatif, 6 h plus tard)* Cliquer sur un menu | Écran de connexion, message « Votre session a pris fin » | [ ] |

## 1. Déconnexion

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 1.1 | Après le redémarrage, faire F5 sur une page déjà ouverte | Retour à l'écran de connexion avec « Votre session a pris fin. Veuillez vous reconnecter. » | [x] |
| 1.2 | Se connecter avec `nimon` (fenêtre privée), puis cliquer sur **Déconnexion** | Écran de connexion, sans message d'erreur ; le cookie `GBUFET_TOKEN` a disparu (F12 → Cookies) | [x] |
| 1.3 | Journal d'audit (admin) | Ligne `LOGOUT` pour `nimon` | [x] |

## 2. Sessions coupées par l'admin

Pour chaque ligne : `nimon` connecté dans la fenêtre privée, l'admin agit dans la fenêtre normale, puis `nimon` clique sur un menu.

| # | Action de l'admin (écran Utilisateurs) | Résultat attendu côté `nimon` | OK |
|---|----------------------------------------|-------------------------------|----|
| 2.1 | Changer son rôle (puis le remettre à ADAM) | Renvoyé à l'écran de connexion, message « Votre session a pris fin » ; reconnecté, menus du nouveau rôle | [x] |
| 2.2 | Lui ajouter ou retirer un rôle additionnel (puis remettre) | Idem | [x] |
| 2.3 | Changer sa direction (puis la remettre à DAM) | Idem | [x] |
| 2.4 | Le désactiver | Idem ; la reconnexion est refusée (compte désactivé). Le réactiver ensuite | [x] |
| 2.5 | Réinitialiser son mot de passe | Idem ; la reconnexion avec le mot de passe provisoire mène à l'écran de définition du mot de passe | [x] |
| 2.6 | Modifier seulement son téléphone | **Pas** de déconnexion | [x] |

## 3. Changement de mot de passe

| # | Action | Résultat attendu | OK |
|---|--------|------------------|----|
| 3.1 | Se connecter avec `nimon` dans la fenêtre privée **et** dans un autre navigateur (Edge ou Firefox) | Deux sessions ouvertes | [x] |
| 3.2 | Dans la fenêtre privée : menu utilisateur → Changer le mot de passe | Succès ; on **reste connecté** et on peut naviguer | [x] |
| 3.3 | Dans l'autre navigateur, cliquer sur un menu | Renvoyé à l'écran de connexion, message « Votre session a pris fin » | [x] |
| 3.4 | Premier login d'un compte au mot de passe provisoire (celui de 2.5) : définir le mot de passe | Arrivée sur le tableau de bord, navigation normale (pas de retour à la connexion) | [x] |

## Anomalies constatées

| Date | # | Description | Log / message |
|------|---|-------------|---------------|
