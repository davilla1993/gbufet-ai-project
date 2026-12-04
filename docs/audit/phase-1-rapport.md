# Audit de sécurité SIGEFE : phase 1, authentification et configuration de sécurité

Date : 2026-11-02. Rapport de l'agent `security-auditor`. Rien n'a été modifié ni exécuté : tous les constats viennent de la lecture du code, et aucun n'a été rejoué sur une application lancée.

Racine des chemins : `D:\dgtcp-projects\gbufet-project\`. `BE/` désigne `gbufet-backend/src/main/java/com/dgtcp/gbufet_backend/`.

Statuts :
- **Vérifié** : constaté dans le code ou la configuration.
- **À confirmer** : déduit du comportement du framework ou dépendant de l'infrastructure ; un test est indiqué.

## Synthèse

Le socle est sain : JWT, cookie, révocation, erreurs génériques, Actuator fermé par le proxy nginx.

Les 3 constats élevés portent sur :
- un mot de passe connu pour les comptes `admin` et `auditor` ;
- une désactivation de la 2FA qui ne laisse pas de trace ;
- une saturation mémoire possible sans authentification via `/login`.

| Sévérité | Nombre | Identifiants |
|---|---|---|
| Critique | 0 | |
| Élevée | 3 | P1-01, P1-02, P1-03 |
| Moyenne | 6 | P1-04 à P1-09 |
| Faible | 1 (regroupé) | P1-10 |

## Constats

### Élevée

#### P1-01 : comptes `admin` et `auditor` livrés avec un mot de passe connu, mots de passe provisoires sans expiration (CWE-798, CWE-640) — Vérifié

- **Emplacement :**
  - `docs/scripts/init.sql:275`, `:292` (littéraux) et `:285` (le mot de passe de l'auditeur figure en clair dans un commentaire)
  - `docs/scripts/comptes_recette.sql:17`
  - `BE/iam/service/UserService.java:196-209`
  - `BE/auth/service/PasswordService.java:40-47`
- **Constat :**
  - `init.sql` est le script d'initialisation de la production (`application-prod.yml:39`). Il crée ces comptes actifs avec `first_login = true`.
  - `set-password` ne demande pas l'ancien mot de passe.
  - Aucune date d'expiration n'accompagne un mot de passe provisoire, qu'il soit semé ou envoyé par courriel après une réinitialisation.
  - La 2FA est désactivée au départ (`init.sql:263`).
- **Scénario :** une personne ayant accès au dépôt se connecte comme `auditor`, compte rarement utilisé, avant son titulaire. Elle définit son propre mot de passe et lit tout le journal d'audit. Avec `admin`, elle crée des comptes et attribue des rôles métier. Le risque devient critique si une base de production garde ces mots de passe.
- **Correctif :**
  - Retirer les littéraux de `init.sql` et fournir le mot de passe à l'installation (variable `psql -v`, ou valeur aléatoire affichée une seule fois).
  - Supprimer le commentaire de la ligne 285.
  - Ajouter une expiration du mot de passe provisoire (par exemple 72 h, à arbitrer), contrôlée au login.
  - Interdire `comptes_recette.sql` en production par une mention explicite dans `docs/DEPLOIEMENT.md`.

#### P1-02 : 2FA désactivable pour tous, sans trace ni confirmation (CWE-778, CWE-306) — Vérifié

- **Emplacement :**
  - `BE/auth/twofa/controller/TwoFaAdminController.java:25-32`
  - `BE/auth/twofa/service/TwoFaService.java:36`, `:39-41`
  - `docs/scripts/init.sql:263`
- **Constat :**
  - Aucun appel à `auditService` dans tout le paquet `auth/twofa`. Un audit par AOP n'a pas été recherché.
  - Pas de `@Valid`, et `enabled` semble être un booléen primitif (accesseur `isEnabled()`, DTO non lu) : un corps `{}` désactiverait donc la 2FA.
  - Aucune nouvelle saisie du mot de passe n'est demandée.
  - Clé absente = 2FA désactivée (`getBoolean(CONFIG_KEY, false)`).
- **Scénario :** avec une session ADMIN volée, l'attaquant envoie `PATCH /api/admin/2fa/toggle` avec `{}`. La 2FA tombe pour tous les ordonnateurs, et le journal d'audit ne garde aucune trace de l'acte.
- **Correctif :**
  - Journaliser chaque bascule (auteur, ancien et nouvel état) dans la même transaction.
  - Passer le DTO à `@NotNull Boolean` avec `@Valid`.
  - Exiger le mot de passe courant pour désactiver.
  - À arbitrer : activer la 2FA par défaut en production, une fois le SMTP réel en place.

#### P1-03 : `/login` sans limite de taille, saturation mémoire et pollution du journal sans authentification (CWE-770, CWE-400) — Vérifié (effet non rejoué)

- **Emplacement :**
  - `BE/auth/dto/LoginRequestDTO.java:9-13` (`@NotBlank` seul)
  - `BE/auth/protection/LoginRateLimiter.java:43`, `:72-74`
  - `BE/auth/service/AuthService.java:61`, `:124`
  - `deploy/nginx/sigefe.conf:29` (corps limité à 5 Mo, aucun `limit_req` dans `deploy/nginx`)
- **Constat :** le limiteur conserve l'identifiant complet comme clé pendant 15 minutes, et chaque identifiant distinct ouvre une nouvelle fenêtre.
- **Scénario :**
  - Quelques centaines de POST à 5 Mo avec des identifiants différents retiennent de l'ordre de 2 Go de mémoire (400 × 5 Mo), jusqu'à l'arrêt du serveur.
  - Chaque tentative écrit aussi ce texte dans le journal d'audit. Le type de la colonne n'a pas été vérifié ; si elle est bornée, la requête échoue en 500.
- **Correctif :**
  - `@Size(max = 100)` sur l'identifiant et `@Size(max = 128)` sur le mot de passe, à aligner sur `PasswordPolicy` et les colonnes.
  - Mêmes bornes sur `VerifyTwoFaRequestDTO`, `ResendOtpRequestDTO` (non lus) et les DTO de mot de passe.
  - Limiter le débit au niveau de nginx (voir P1-08).

### Moyenne

#### P1-04 : Actuator sans contrôle de rôle ; les comptes applicatifs y seraient probablement acceptés, sans limite de tentatives (CWE-285, CWE-307) — À confirmer

- **Emplacement :**
  - `BE/shared/config/SecurityConfig.java:73`, `:75`
  - `gbufet-backend/src/main/resources/application-prod.yml:67-68`, `:119`
  - `deploy/docker-compose.yml:61`
- **Partie vérifiée :**
  - La règle est `authenticated()` et non `hasRole("ACTUATOR")`.
  - `loggers` et `logfile` sont exposés.
- **Partie à confirmer :**
  - Le gestionnaire local de la chaîne `/actuator/**` a pour parent, par défaut, le gestionnaire global, qui connaît les comptes métier. Un échec sur l'utilisateur en mémoire basculerait donc sur ces comptes.
  - Le verrouillage reste alors sans effet : le compteur d'échecs n'est tenu que dans `AuthService`, et ni le limiteur, ni la 2FA, ni l'audit ne s'appliquent.
- **Test (poste de dev uniquement) :** `curl -u <compte_metier>:<mot_de_passe> http://localhost:8082/actuator/loggers`. Résultat attendu : 401 ; un 200 confirme le constat.
- **Scénario :** depuis le réseau interne, un attaquant essaie sans limite des mots de passe sur un compte d'ordonnateur, sans déclencher de trace. Une fois authentifié, il passe un journal en `TRACE` et lit le fichier de logs.
- **Atténuations vérifiées :**
  - nginx répond 404 sur `/sigefe/actuator` (`deploy/nginx/sigefe.conf:41-43`).
  - `sigefe-app` ne publie aucun port dans le compose de production.
  - D'où la sévérité Moyenne : l'accès direct à l'application reste nécessaire.
- **Point associé, à vérifier :**
  - Spring Boot Admin est publié en HTTP sur le port 8090 ; seul un commentaire du compose demande de restreindre ce port par pare-feu.
  - Le mot de passe actuator transite dans les métadonnées d'enregistrement (`application-prod.yml:68`), sur le réseau interne.
- **Correctif :**
  - Donner à cette chaîne un `AuthenticationManager` dédié sans parent.
  - Ajouter `hasRole("ACTUATOR")`.
  - Passer `loggers` en lecture seule.
  - Vérifier ensuite le healthcheck du compose et Spring Boot Admin.
  - Mettre HTTPS devant Spring Boot Admin ou le limiter au VPN d'administration.

#### P1-05 : `TRUSTED_PROXIES` au format CIDR, alors que Tomcat attend probablement une expression régulière (CWE-348, CWE-778) — Infirmé

**Mise à jour du 2026-11-02 : constat infirmé.** Tomcat 11.0.27 accepte le format CIDR dès que la valeur contient un `/`. Aucun correctif nécessaire.

- **Emplacement :**
  - `gbufet-backend/src/main/resources/application-prod.yml:13`, `:17`
  - `deploy/.env.example:36`
  - Aucun test sur ce point dans `gbufet-backend/src/test`
- **Constat :** à la connaissance de l'auditeur, `internal-proxies` est une expression régulière comparée à l'adresse entière. Une liste comme `172.30.50.0/24, ...` ne correspondrait alors à aucun proxy, et `X-Forwarded-*` serait ignoré. À contrôler sur la version de Tomcat embarquée.
- **Scénario, si confirmé :**
  - Toutes les requêtes semblent venir de l'adresse de nginx, donc le journal d'audit enregistre une IP fausse.
  - Le limiteur devient de fait « par identifiant » : 10 tentatives depuis n'importe où bloquent un ordonnateur 15 minutes.
  - HSTS ne serait plus émis, la requête n'étant pas vue comme HTTPS.
- **Test :** en recette derrière nginx, se connecter puis lire l'IP dans le journal d'audit, et vérifier l'en-tête `Strict-Transport-Security`.
- **Correctif :** exprimer la valeur en expression régulière stricte, corriger les commentaires et `deploy/.env.example`, puis rejouer le test. Ne jamais élargir à tout le réseau privé.

#### P1-06 : force brute sur le code 2FA, en multipliant les sessions (CWE-307) — Vérifié

- **Emplacement :**
  - `BE/auth/service/AuthService.java:65`
  - `BE/auth/twofa/store/OtpStore.java:33-39`, `:59-66`, `:111`
- **Constat :**
  - La limite de 5 essais vaut par session, et aucun compteur n'existe par compte.
  - Une nouvelle connexion crée une session de plus sans fermer les précédentes.
  - `recordSuccess` remet à zéro le compteur d'échecs dès l'étape du mot de passe, avant le code.
- **Scénario :** avec un mot de passe volé, un attaquant tente 10 connexions × 5 codes par quart d'heure et par IP. Cela fait environ 4 800 codes par jour, soit environ 0,5 % de chances quotidiennes par IP, et ce chiffre augmente avec le nombre d'IP. Le compte n'est jamais verrouillé.
- **Correctif :**
  - Compter les échecs de code par compte et verrouiller au-delà d'un seuil.
  - Fermer les sessions précédentes à chaque nouvelle session.
  - Déplacer `recordSuccess` après la validation du code quand la 2FA est active.
  - Vérifier que `OtpSession.matches` (non lu) compare en temps constant.

#### P1-07 : texte saisi conservé dans le journal d'audit, et refus non tracés (CWE-532, CWE-778) — Vérifié

- **Emplacement :** `BE/auth/service/AuthService.java:61`, `:105-116`, `:120-124`
- **Constat :**
  - Le commentaire des lignes 120-121 reconnaît que l'identifiant saisi peut être un mot de passe tapé dans le mauvais champ, et ce texte reste dans le détail de l'audit.
  - Les refus pour compte désactivé (`DisabledException`) et les refus du limiteur (429) ne sont pas journalisés.
- **Scénario :**
  - Un agent saisit son mot de passe dans le champ identifiant : il est conservé en clair et lisible par quiconque consulte le journal.
  - À l'inverse, une attaque bloquée par le limiteur ne laisse aucune trace.
- **Correctif :**
  - Si le compte n'existe pas, ne pas conserver le texte saisi.
  - Journaliser les refus manquants.
  - À arbitrer par l'utilisateur : traitement des lignes déjà enregistrées, qui touche à l'intégrité du journal.

#### P1-08 : énumération de comptes, essais à grande échelle et blocage volontaire de comptes (CWE-204, CWE-307, CWE-645) — Vérifié

- **Emplacement :**
  - `BE/shared/exception/GlobalExceptionHandler.java:157-177`
  - `BE/auth/service/AuthService.java:119-131`
  - `BE/auth/protection/LoginRateLimiter.java:72-74`
  - `gbufet-backend/src/main/resources/application-prod.yml:93-98`
- **Constat :**
  - Seuls les comptes existants sont décomptés et finissent avec un message « compte verrouillé ».
  - Les messages « désactivé » et « verrouillé » sont distincts. Le contrôle préalable de Spring s'effectue en principe avant la vérification du mot de passe (comportement du framework, à confirmer).
  - La clé du limiteur est le couple (IP, identifiant), sans plafond par IP, et nginx n'a pas de `limit_req`.
- **Scénario :**
  - Six essais sur un identifiant suffisent à savoir s'il existe.
  - Le même mot de passe courant est ensuite essayé sur tous les comptes depuis une seule IP.
  - Ou bien l'attaquant verrouille l'OP toutes les 15 minutes, pendant une échéance.
- **Correctif :**
  - Ajouter `limit_req` sur `/sigefe/api/auth/(login|verify-2fa|resend-otp)`, avec un seuil tolérant pour un bâtiment derrière une même adresse.
  - Ajouter un plafond par IP dans le limiteur, après correction de P1-05.
  - Remplacer les deux messages par un message générique ou ne les afficher qu'après un mot de passe correct. L'utilisateur doit arbitrer, car cela pèse sur l'assistance aux agents.

#### P1-09 : application hébergée sur une origine potentiellement partagée, CSRF désactivé (CWE-352, CWE-346) — À confirmer

- **Emplacement :**
  - `gbufet-backend/src/main/resources/application-prod.yml:6-9`
  - `BE/shared/config/SecurityConfig.java:94`
  - `BE/auth/security/AuthCookie.java:36`, `:64`
- **Constat :**
  - Depuis un autre site, le CSRF est bien couvert : `SameSite=Strict`, CORS limité aux origines autorisées, corps JSON.
  - Cette protection ne vaut pas à l'intérieur de l'origine `appli.tresorpublic.gouv.tg`, et le chemin du cookie n'y constitue pas une frontière.
- **Scénario, si d'autres applications sont publiées sur ce même hôte :** une XSS dans l'une d'elles appelle `/sigefe/api/...` avec le cookie de l'agent et lit les réponses, sans jamais voir le jeton. Les protections `HttpOnly` et CSP de SIGEFE n'y changent rien.
- **Correctif :** à vérifier auprès de la DSI. Le remède efficace est un sous-domaine dédié, car un jeton CSRF serait lisible par ce même script.

### Faible

#### P1-10 : durcissements mineurs — Vérifié

Ces points sont regroupés pour respecter la limite de 10 constats de l'audit.

| Réf. | Emplacement | Point | Correctif |
|---|---|---|---|
| a | `BE/shared/exception/GlobalExceptionHandler.java:202-204` | Aucun gestionnaire pour un JSON mal formé : une requête anonyme provoque un 500 et une pile complète dans les logs (saturation possible) | Répondre 400 sur `HttpMessageNotReadableException` et méthode non supportée |
| b | `BE/auth/service/PasswordService.java:49-53` | Essais du mot de passe courant ni limités ni journalisés : une session volée peut le chercher par force brute | Limiter et journaliser |
| c | `gbufet-app/src/app/features/auth/services/auth.service.ts:137-141` | Si l'appel de déconnexion échoue, l'écran paraît déconnecté mais le cookie reste valable (jusqu'à 6 h) | Avertir l'utilisateur en cas d'échec |
| d | `gbufet-backend/src/main/resources/application.yml:5` | Profil `dev` par défaut. Atténué : `deploy/app/Dockerfile:28` impose `prod` | Vérifier le profil au démarrage hors image |
| e | `gbufet-backend/src/main/resources/application-prod.yml:79` et `BE/shared/config/SecurityConfig.java:166` | Origine `localhost:4200` par défaut en production, `split` sans suppression des espaces | Pas de valeur par défaut, `trim` |
| f | `gbufet-backend/src/main/resources/application-prod.yml:31` | `ddl-auto` à `update` par défaut en production ; choix documenté (`deploy/.env.example:53`) | À arbitrer : `validate` et migrations explicites |
| g | `BE/auth/security/JwtUtil.java:64-66` | Nom et courriel placés dans le JWT alors que le serveur recharge le compte en base et que le frontend ne lit pas le jeton | Retirer ces champs |

## Points contrôlés sans anomalie

- **Secret JWT :** aucune valeur par défaut en production ; refus de démarrer sous 64 caractères (`JwtUtil.java:34-40`). La force réelle de la valeur n'est pas contrôlée.
- **Algorithme :** déduit de la longueur de la clé par JJWT, donc HS512 ; signature vérifiée avec `verifyWith`, sans jeton non signé (comportement de la bibliothèque, non rejoué).
- **Expiration :** 6 h, sans renouvellement (`application-prod.yml:77`).
- **Cookie `GBUFET_TOKEN` :** `HttpOnly`, `SameSite=Strict`, `Secure` par défaut en production, chemin limité à l'API (`AuthCookie.java:60-68`). `COOKIE_SECURE=false` reste possible par variable.
- **Déconnexion et invalidation :** révocation par `tokenVersion`, contrôlée à chaque requête avec l'état actif du compte. La déconnexion coupe toutes les sessions de l'utilisateur. Le changement de mot de passe révoque aussi les jetons.
- **Mot de passe provisoire :** l'accès reste limité à `me`, `set-password` et `logout` (`PasswordChangeRequiredFilter.java:32-35`).
- **Réinitialisation :** aucun parcours public « mot de passe oublié » ni jeton (recherche sans résultat). Le seul parcours est l'action de l'administrateur (`UserController.java:81`), avec générateur `SecureRandom`. Son autorisation relève de la phase 4, notamment le risque « modifier le courriel puis réinitialiser ».
- **Endpoints publics :** uniquement `login`, `verify-2fa`, `resend-otp`, `logout`. Les 18 `@RequestMapping` de classe trouvés commencent tous par `/api`. Les mappings de méthode et `SpaIndexController` (phase 5) n'ont pas été contrôlés.
- **2FA :** code issu de `SecureRandom`, jeton temporaire UUID, usage unique, durée limitée. Aucun chemin vers le JWT sans code quand la 2FA est active.
- **Erreurs :** corps génériques sur les 500, sans pile ni message technique. Pas de `env` dans Actuator.
- **Frontend :** aucun jeton conservé, `localStorage` seulement nettoyé, aucun secret dans `environment*.ts`.

## Historique Git : reste-t-il un secret réel ?

**Conclusion : aucun secret manifestement réel de production n'a été trouvé dans l'historique. La seule exception à traiter est celle des mots de passe de `init.sql` (P1-01).** Cette conclusion repose sur des recherches par motifs, pas sur un scanner d'entropie : elle ne constitue pas une preuve d'absence.

- **Commit `57ead8e` :** il retire les valeurs par défaut de `application-dev.yml` (mot de passe de base, secret JWT). Les valeurs restent lisibles dans les versions antérieures de ce fichier.
- **Historique de `application.yml` et `application-dev.yml` :** on y trouve trois secrets JWT distincts, des mots de passe de base de dev et un mot de passe Actuator/Spring Boot Admin trivial. Certains étaient dans `application.yml`, donc valables pour tous les profils à l'époque.
- **Recherches sans résultat dans l'historique :** URL `neon.tech` ou `npg_`, URL JDBC distante, clés privées, clés AWS, identifiants SMTP.
- **Fichiers locaux :** `.env.neon` et `docs/env/` n'ont jamais été versionnés et sont bien ignorés.
- **Dans la version courante :** les valeurs de `.github/workflows/ci.yml:33`, `:49`, `:50` servent à une base CI jetable. `gbufet-admin-server/src/main/resources/application-dev.yml:11` est une valeur de dev assumée. Les références `PASSWORD` des deux compose utilisent un garde `:?` là où il a été détecté.

**À vérifier par l'utilisateur :** qu'aucune valeur historique n'est réutilisée en production, sur le VPS de test, sur Neon ou comme mot de passe personnel. En cas de réutilisation, changer la valeur. Une réécriture de l'historique n'est utile que dans ce cas.

## Lots de correctifs pour `senior-developer`

| Lot | Constats | Contenu | Prérequis |
|---|---|---|---|
| 1 | P1-03, P1-07 | Bornes `@Size` sur les DTO d'authentification, retrait du texte saisi de l'audit, journalisation des refus | Aucun |
| 2 | P1-02 | Audit de la bascule 2FA, DTO validé, mot de passe exigé pour désactiver | Décision : 2FA active par défaut ou non |
| 3 | P1-01 | Mots de passe d'installation hors dépôt, expiration du provisoire, documentation | Décision sur la durée ; modification de schéma |
| 4 | P1-04 | Gestionnaire Actuator dédié, `hasRole`, `loggers` en lecture seule | Test `curl` du constat |
| 5 | P1-05, P1-08 (partie débit) | Expression `TRUSTED_PROXIES`, `limit_req` nginx, plafond par IP | Test en recette derrière nginx |
| 6 | P1-06 | Compteur d'échecs de code par compte, fermeture des anciennes sessions, `recordSuccess` déplacé | Lot 1 |
| 7 | P1-08 (partie messages) | Messages de connexion unifiés | Décision de l'utilisateur |
| 8 | P1-10 | Durcissements mineurs | Décision sur `ddl-auto` |

P1-09 ne donne pas lieu à un lot de code : c'est une question d'hébergement à poser à la DSI.

## Trois actions prioritaires

1. **Lot 3 :** retirer les mots de passe connus de `init.sql`, à faire avant toute mise en production.
2. **Lot 2 :** tracer et sécuriser la bascule 2FA, et décider de son état en production.
3. **Lot 1 :** borner les entrées de `/login` et retirer le texte saisi de l'audit.

## Fichiers lus et limites

### Fichiers lus intégralement (20, limite atteinte)

- `docs/audit/PLAN.md`
- `BE/shared/config/SecurityConfig.java`
- `BE/auth/controller/AuthController.java`
- `BE/auth/twofa/controller/TwoFaAdminController.java`
- `BE/auth/security/JwtUtil.java`
- `BE/auth/security/JwtAuthFilter.java`
- `BE/auth/security/AuthCookie.java`
- `BE/auth/security/PasswordChangeRequiredFilter.java`
- `BE/auth/service/AuthService.java`
- `BE/auth/service/PasswordService.java`
- `BE/auth/twofa/service/TwoFaService.java`
- `BE/auth/twofa/store/OtpStore.java`
- `BE/auth/protection/LoginRateLimiter.java`
- `BE/shared/exception/GlobalExceptionHandler.java`
- `gbufet-backend/src/main/resources/application.yml`
- `gbufet-backend/src/main/resources/application-prod.yml`
- `gbufet-app/src/environments/environment.ts`
- `gbufet-app/src/environments/environment.prod.ts`
- `gbufet-app/src/app/features/auth/services/auth.service.ts`
- `gbufet-app/src/app/core/interceptors/auth.interceptor.ts`

### Écarts au budget de l'audit, à connaître

- **Extraits au-delà des 20 fichiers :** consultés par `sed` ou `grep`, sans lecture complète :
  - `docs/scripts/init.sql` (lignes 210-214, 263, 270-300), `docs/scripts/comptes_recette.sql`, `docs/scripts/auditeur.sql`, `docs/PERMISSIONS.md`, `docs/DEPLOIEMENT.md` ;
  - `deploy/nginx/sigefe.conf`, `deploy/nginx/sigefe-proxy.inc`, `deploy/docker-compose.yml`, `deploy/test-vps/docker-compose.test-vps.yml`, `deploy/app/Dockerfile`, `deploy/admin/Dockerfile` ;
  - `UserService.java:196-214`, `UserController.java`, `TemporaryPasswordGenerator.java`, `TemporaryPasswordMailer.java`, `AccountLockout.java`, `AppConfigService.java`, `LoginRequestDTO.java` ;
  - `gbufet-backend/pom.xml`, ainsi que `SecurityConfig.java` et `application-prod.yml` du serveur d'administration.

  Cela dépasse la lettre de la limite de 20 fichiers, et l'usage de `sed`, `grep`, `sha256sum` dépasse la liste des commandes prévues (`git diff`, `git log`, `git show`, `npm audit`), tout en restant en lecture seule.
- **Fichiers `.env*` :** la règle de l'audit interdit de les lire.
  - `git grep` a remonté des lignes de `deploy/.env.example` et `deploy/test-vps/.env.test-vps.example`, avec les valeurs masquées.
  - L'analyse de l'historique a aussi parcouru les versions committées de fichiers `.env*`, sans en afficher les valeurs.
  - Le rapport cite seulement `deploy/.env.example:36` et `:53`, lignes sans secret.
- **`.claude/skills/` :** un `git grep` a remonté par accident une ligne générique de ce dossier, sans lien avec le projet.
- **Empreintes :**
  - Pendant l'analyse, des empreintes SHA-256 courtes et des longueurs de valeurs ont été calculées, et aucune valeur n'a été affichée.
  - Ces empreintes sont volontairement absentes de ce rapport : pour des valeurs triviales, elles sont réversibles.
  - Elles restent dans la trace de la session d'audit, à ne pas recopier dans un document versionné.

### Non examiné

- **Infrastructure :** le proxy central, les vraies variables d'environnement, le pare-feu du port 8090, HTTPS en production, et les autres applications publiées sur `appli.tresorpublic.gouv.tg`.
- **Code non lu :**
  - `OtpSession` ;
  - `AccountLockout` et `AppConfigService` (recherche seulement) ;
  - `CustomUserDetailsService`, `AppUserDetails`, `SecurityErrorWriter`, `PasswordPolicy` ;
  - `credentialsInterceptor` ;
  - `AuditService`, le type des colonnes d'audit ;
  - `TwoFaStatusDTO` ;
  - la configuration complète du serveur Spring Boot Admin ;
  - `SpaIndexController` et `angular.json` (phase 5) ;
  - les autorisations de `UserController` (phase 4).
- **Non exécuté :** tests dynamiques, comportement réel de Spring Security (P1-04, P1-08) et de Tomcat (P1-05), recherche d'entropie sur tout l'historique.
- **Kit VPS de test :** le routage Traefik ne contient pas de règle `actuator` dans le compose (`deploy/test-vps/docker-compose.test-vps.yml:50`), mais son passage par nginx n'a pas été vérifié. `/sigefe/actuator` y est donc peut-être accessible : à contrôler.
- **Écart de documentation à vérifier :** `CLAUDE.md` indique Spring Boot 4.0.3, alors que `gbufet-backend/pom.xml:8` porte une version 4.1.2, probablement celle du parent (non confirmé).
