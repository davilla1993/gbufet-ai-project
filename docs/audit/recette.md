# Recettes de l'audit de sécurité

Recettes manuelles des correctifs de l'audit, à faire plus tard. Cocher chaque étape une fois validée.

## Lot 3 : expiration des mots de passe provisoires (24 h)

- [x] Créer un compte, puis se connecter avec le mot de passe provisoire : l'écran de définition du mot de passe s'affiche.
- [x] Mettre `temporary_password_expires_at` dans le passé sur ce compte, puis se reconnecter avec le bon mot de passe : le message d'expiration s'affiche sur l'écran de connexion, sans code 2FA ni session ouverte, et l'entrée `LOGIN_EXPIRED_PASSWORD` apparaît au journal d'audit.
- [x] Réinitialiser le mot de passe en tant qu'administrateur : le nouveau mot de passe provisoire fonctionne.
- [x] Définir son mot de passe, puis se reconnecter : la connexion fonctionne, même après la date d'échéance d'origine.
- [x] Ouvrir une session avec un mot de passe provisoire, mettre l'échéance dans le passé, puis tenter de définir le mot de passe : refus avec le message d'expiration.
- [x] Se connecter avec un compte créé par `init.sql` : rien ne change.

## Lot 1 : limites de saisie et journal d'audit

- [x] Se connecter avec un identifiant de plus de 20 caractères, puis avec un mot de passe de plus de 25 caractères : la connexion est refusée avec un message d'erreur.
- [x] Créer un compte avec un identifiant de 21 caractères : le formulaire affiche « Maximum 20 caractères ».
  - *Recette du 09/11 : serveur : refus « L'identifiant ne doit pas dépasser 20 caractères » ; message du formulaire non vérifié à l'écran.*
  - *Recette du 17/11 : « Maximum 20 caractères » affiché sous le champ.*
- [x] Se connecter avec un identifiant inexistant : le journal d'audit montre `LOGIN_FAILED`, utilisateur « inconnu », sans le texte saisi.
- [x] Se connecter sur un compte désactivé : le journal d'audit montre `LOGIN_DISABLED`.
- [x] Dépasser la limite de tentatives avec un identifiant existant : le journal d'audit montre `LOGIN_RATE_LIMITED` avec le compte. Recommencer avec un identifiant inconnu : l'utilisateur est « inconnu ».

## Lot 2 : traçabilité de la bascule 2FA

- [x] Avec un compte ayant la permission `2fa:manage`, activer puis désactiver la 2FA : l'écran reflète le nouvel état.
  - *Recette du 09/11 : serveur : bascule et état relu conformes ; affichage de l'écran non vérifié.*
  - *Recette du 18/11, sur une pile Docker jetable (base neuve) : l'écran passe « Activé » puis « Désactivé » à chaque bascule.*
- [x] Ouvrir le journal d'audit avec un compte AUDITOR : une entrée `UPDATE_2FA` apparaît par bascule, avec l'auteur, l'ancien et le nouvel état, la date et l'IP.
- [x] Envoyer `PATCH /api/admin/2fa/toggle` avec le corps `{}` et le cookie d'un compte autorisé : réponse 400, état de la 2FA inchangé, aucune nouvelle entrée au journal.

## Lot 4 : accès Actuator

Poste de dev, backend démarré sur le port 8082.

- [x] Compte métier refusé : `curl -i -u <compte_metier>:<mot_de_passe> http://localhost:8082/actuator/loggers` répond 401.
- [x] Identifiants Actuator acceptés : `curl -i -u <identifiant_actuator>:<mot_de_passe_actuator> http://localhost:8082/actuator/health` répond 200, et de même sur `/actuator/loggers`.
- [x] Sans identifiants : `curl -i http://localhost:8082/actuator/health` répond 401.
- [x] `loggers` en lecture seule : `curl -i -u <identifiant_actuator>:<mot_de_passe_actuator> -X POST -H "Content-Type: application/json" -d '{"configuredLevel":"TRACE"}' http://localhost:8082/actuator/loggers/ROOT` répond 405. Une réponse 204 signifie que la propriété n'est pas prise en compte.
- [x] Spring Boot Admin : lancer `gbufet-admin-server` ; l'instance apparaît UP, avec ses métriques et ses loggers lisibles.
  - *Recette du 18/11, pile Docker jetable : instance `gbufet-backend` UP ; métriques (`jvm.memory.used`), loggers et santé lus par Spring Boot Admin.*
- [x] Application métier : la connexion et l'ouverture d'une page fonctionnent normalement.

## Lot 5 : limite de débit nginx

D'abord valider la syntaxe, Docker démarré, depuis `deploy/nginx` (le nom `sigefe-app` doit être résolvable dans le conteneur) :
`docker run --rm -v "$PWD/sigefe.conf:/etc/nginx/conf.d/sigefe.conf:ro" -v "$PWD/sigefe-proxy.inc:/etc/nginx/conf.d/sigefe-proxy.inc:ro" nginx:1.30-alpine nginx -t`

- [x] Reconstruire l'image nginx et démarrer, puis se connecter normalement : tout passe.
  - *Recette du 18/11 : images reconstruites, pile Docker jetable ; connexion et écran en 200.*
- [x] Envoyer plus de 60 requêtes `POST /sigefe/api/auth/login` en rafale : les premières reçoivent la réponse habituelle de l'application, les suivantes un 429 avec le JSON et `Retry-After`. Après quelques secondes, la connexion refonctionne.
  - *Recette du 18/11 : rafale de 120 : 77 réponses de l'application, 43 refus nginx en 429 (JSON, `Retry-After: 10`) ; connexion de nouveau acceptée quelques secondes après. Une rafale plus courte est arrêtée avant par le limiteur de l'application (429 « quelques minutes »).*
- [x] Pendant le 429, tenter une connexion : le message « Trop de tentatives de connexion… » s'affiche sous le formulaire.
  - *Recette du 18/11 : message affiché sous le formulaire pendant une rafale.*
- [x] Les autres routes (`/sigefe/api/auth/me`, le reste de l'API, l'écran) ne sont jamais limitées.
  - *Recette du 18/11 : pendant la limite, `/auth/me` (401) et l'écran (200) ne reçoivent aucun 429.*

## Lot 6 : codes 2FA erronés

2FA activée, compte de test.

- [x] Saisir 5 codes faux de suite : les messages « il vous reste N essai(s) » s'enchaînent, puis le message de compte verrouillé s'affiche et seul le retour à la connexion est proposé.
  - *Recette du 09/11 : serveur : messages « il vous reste N essai(s) » puis verrouillage conformes ; écran non vérifié.*
  - *Recette du 18/11, pile Docker jetable : « Il vous reste 4… 1 essai(s) », puis « Compte temporairement verrouillé… » ; « Vérifier » et « Renvoyer » sont désactivés, seul le retour à la connexion reste actif.*
- [x] Retenter la connexion avec le bon mot de passe : le compte est indiqué verrouillé et aucun code n'est envoyé. Le déverrouillage par un administrateur fonctionne ; sinon le compte se déverrouille seul après 15 minutes.
- [x] Se connecter deux fois de suite sans valider, puis saisir le code de la première session : « Session expirée, veuillez vous reconnecter ». Le code de la seconde fonctionne.
- [x] Dans une même session, demander un renvoi de code après le délai : il fonctionne, avec les limites habituelles.
- [x] Saisir 2 codes faux, puis un bon code. Se reconnecter et saisir 4 codes faux : le compte n'est pas verrouillé.
- [x] Saisir 3 mots de passe faux, puis le bon mot de passe et 2 codes faux : le compte est verrouillé.
- [x] Le journal d'audit montre les lignes `2FA_FAILED` puis `ACCOUNT_LOCKED`.
- [x] 2FA désactivée : connexion, échecs de mot de passe et verrouillage ne changent pas. Un mot de passe provisoire expiré est toujours refusé avant l'envoi d'un code.

## Lot 7 : messages de connexion

- [x] Identifiant inexistant, puis compte normal avec un mauvais mot de passe : même message « identifiant ou mot de passe incorrect », même code 401.
- [x] Verrouiller un compte par plusieurs mots de passe faux, puis saisir encore un mot de passe faux : message générique, `LOGIN_FAILED_LOCKED` au journal, pas de nouveau `ACCOUNT_LOCKED`, heure de déverrouillage inchangée.
- [x] Même compte verrouillé avec le bon mot de passe : message « compte verrouillé », `LOGIN_BLOCKED` au journal.
- [x] Compte désactivé avec un mauvais mot de passe : message générique et `LOGIN_FAILED_DISABLED`. Avec le bon mot de passe : « compte désactivé » et `LOGIN_DISABLED`. Après réactivation : connexion normale, sans verrou résiduel.
- [x] 2FA active : plusieurs codes faux jusqu'au verrouillage, puis le bon mot de passe : message « verrouillé ».
- [x] Mot de passe provisoire expiré avec le bon mot de passe : message d'expiration inchangé.

## Lot 8 : durcissements mineurs

- [x] Déconnexion : se connecter, couper le backend, cliquer sur Déconnexion. L'écran de connexion s'affiche avec un avertissement. Backend en marche : aucun avertissement.
  - *Recette du 17/11 : backend rendu injoignable depuis le navigateur : écran de connexion avec « …la session n'a peut-être pas été fermée sur le serveur… » ; backend en marche : aucun avertissement.*
- [x] Changement de mot de passe, avec un mauvais mot de passe actuel : « Le mot de passe actuel est incorrect. » puis, au 5e essai, « Trop de mots de passe actuels incorrects… ». La session reste ouverte, mais une nouvelle connexion du compte est refusée.
- [x] Pendant le verrou, un nouvel essai de changement donne le même message. Après déverrouillage, le changement avec le bon mot de passe réussit.
- [x] Le journal d'audit montre les échecs `CHANGE_PASSWORD` et `ACCOUNT_LOCKED`.
- [x] Requêtes invalides, avec curl : un JSON tronqué sur un endpoint existant répond 400 « La requête est mal formée. », avec une seule ligne dans les logs ; un `DELETE` sur un endpoint `GET` répond 405.
  - *Recette du 09/11 : réponses 400 « La requête est mal formée. » et 405 conformes ; nombre de lignes de log non vérifiable (logs en console).*
  - *Recette du 18/11, pile Docker (logs du conteneur) : une seule ligne WARN « Requête refusée (400) » pour le JSON tronqué, une seule « (405) » pour le DELETE.*
- [x] Profil prod : sans `CORS_ALLOWED_ORIGINS`, l'application refuse de démarrer. Avec `CORS_ALLOWED_ORIGINS=" https://a.tg , "`, elle démarre et n'autorise que `https://a.tg`.
  - *Recette du 18/11 : sans valeur, refus de démarrer (« CORS_ALLOWED_ORIGINS doit contenir au moins une origine. ») ; avec `" https://a.tg , "`, `https://a.tg` autorisée, une autre origine reçoit 403.*
- [x] Connexion, 2FA, `/auth/me` et navigation fonctionnent normalement.

## Phase 2, lot 1 : références de liquidation

- [x] Sur un exercice qui a déjà des liquidations, créer un brouillon : sa référence vaut le plus grand numéro existant + 1, et la colonne `dernier_numero_liquidation` de l'exercice est renseignée.
- [x] Supprimer ce brouillon, puis en créer un nouveau : le numéro est supérieur au précédent, sans erreur 500.
- [x] Créer 3 liquidations, supprimer la deuxième, en créer une nouvelle : la création réussit.
- [x] Créer deux liquidations presque en même temps, dans deux onglets : les références sont distinctes.

## Phase 2, lot 4 : exercice clos et report du solde

- [x] Avec une liquidation en C1, une en C2 ou C3A, une en C4T, une opération en FR1 et une en FR2, créer l'exercice suivant : les trimestres de l'ancien exercice sont tous clôturés.
- [x] Sur l'exercice clos, créer, modifier, soumettre, valider, approuver et autoriser C4T→C4A (y compris en lot) sont refusés. Sur le compte, créer, modifier, soumettre et valider le sont aussi.
  - *Recette du 15/11 : par l'API, 13 refus sur 13. L'autorisation C4T→C4A n'existe qu'à l'unité pour le TGE : pas de lot à tester.*
- [x] Sur l'exercice clos, rejeter une liquidation en C2 ou C3A, une C4T et une opération FR2 reste possible, avec motif visible. Supprimer un brouillon C1 et une opération FR1 aussi.
  - *Recette du 15/11 : par l'API ; C2→C3B, C3A→C4B, C4T→C4R et FR2→FR3B passent, motif enregistré ; brouillons C1 et FR1 supprimés.*
- [x] Exercice ouvert, trimestre clôturé : un dossier déjà soumis peut être approuvé.
  - *Recette du 15/11 : sans objet : la clôture d'un trimestre est refusée tant qu'un dossier y est en cours (décision D5), et les lignes du trimestre clôturé n'ont plus de disponible après le report.*
  - *Recette du 17/11 : sans objet depuis les clôtures à visas : un dossier en cours empêche le visa et la clôture du trimestre.*
- [x] Liquidation : une date d'une autre année ou d'un autre trimestre que celui choisi est acceptée, et changer de trimestre ne modifie pas la date. Sans date, liquidation et opération de compte sont refusées.
  - *Recette du 15/11 : date du 01/03/2025 acceptée pour T2 ; sans date, liquidation et opération refusées (« La date est obligatoire. »). Reste à vérifier à l'écran : changer de trimestre ne modifie pas la date.*
  - *Recette du 17/11 : sans objet pour le changement de trimestre : le trimestre est repris d'office (champ en lecture seule), à la saisie comme à la modification, et la date n'en dépend pas.*
- [x] Créer un exercice alors que le courant a un solde positif : le relevé validé du nouveau montre « Report du solde de l'exercice AAAA » en crédit, sans action possible, et le même solde. L'ancien compte garde le sien.
  - *Recette du 15/11 : solde de 32 070 000 reporté en crédit, validé d'office, sans colonne d'action à l'écran (compte `tge`) ; le compte 2026 garde 32 070 000.*
- [x] Même parcours avec un solde négatif : report en débit de la valeur absolue, solde identique. Avec un solde nul : aucune ligne de report.
  - *Recette du 15/11 : non testé : une seule clôture possible sur la base, faite avec un solde positif.*
  - *Recette du 18/11 (après-midi) : solde nul fait : 2029 ramené à 0 par une opération validée, clos, puis 2030 créé : aucune ligne de report, relevé 2030 vide.*
  - *Recette du 18/11 : solde négatif fait (2028 clos à −1 760 000 après un dépassement autorisé ; 2029 reçoit « Report du solde de l'exercice 2028 » en débit de 1 760 000, solde identique). Solde nul non fait : il faudrait clôturer 2029 et créer 2030.*
- [x] Fermer un trimestre : le solde ne bouge pas.
  - *Recette du 15/11 : 32 070 000 avant et après la clôture de T1.*
- [x] Le journal d'audit montre l'entrée `REPORT_SOLDE`.

## Phase 2, lot 5 : son propre dossier

- [x] Créer et soumettre une liquidation avec `nam`, puis la valider et l'approuver avec `dam` : elle passe en C3A puis C4A.
- [x] Avec un compte de test auquel on ajoute les rôles de saisie et de validation, créer et soumettre un dossier, puis tenter C2→C3A, C2→C4A ou C3A→C4A : refus avec le message « Vous ne pouvez ni valider ni approuver la liquidation LQ-… ».
  - *Recette du 09/11 : compte cumulant saisie et validation : impossible à créer depuis l'application (non-cumul, phase 4) ; à monter directement en base.*
  - *Recette du 17/11 : `recette1` monté en base (CDFM, profils OD, OP et TGE en plus), remis en état ensuite. C2→C3A et C3A→C4A refusés avec ce message ; C2→C4A n'existe pas (« Changement de statut non autorisé »).*
- [x] Même compte, en lot avec un dossier à lui et un d'un autre agent : tout est refusé, et le message nomme le dossier fautif.
  - *Recette du 17/11 : « Liquidation LQ-2028-0004 : Vous ne pouvez ni valider… Aucun élément de la sélection n'a été traité. »*
- [x] Même compte, rejeter son propre dossier en C3B avec motif : le rejet passe.
  - *Recette du 17/11 : rejet passé, motif enregistré.*
- [x] Une demande de dépassement C4T créée par ce compte : sa décision C4T→C4A par lui-même est refusée.
  - *Recette du 17/11 : en profil TGE, C4T→C4A sur son propre dossier refusé.*
- [x] Créer et soumettre une opération avec `chef_consignation`, puis la valider avec `tge` : le solde est mis à jour. Avec un compte CDCF + TGE, valider sa propre opération : refus.
  - *Recette du 09/11 : saisie par `chef_consignation` et validation par `tge` : OK ; compte CDCF + TGE impossible à créer (non-cumul, phase 4).*
  - *Recette du 17/11 : `recette2` monté en base (CDCF + TGE), remis en état ensuite : validation de sa propre opération refusée, opération restée en FR2.*

## Phase 2, lot 2 : modification et suppression de brouillons

- [x] Parcours normal : modifier puis supprimer un brouillon de liquidation et une opération de compte fonctionnent comme avant.
  - *Recette du 09/11 : liquidation et opération de compte modifiées puis supprimées par l'API, après correctif ; écran non vérifié.*
  - *Recette du 17-18/11 : liquidation et opération du compte modifiées puis supprimées à l'écran.*
- [x] Deux sessions, sur un même brouillon : l'une le soumet, l'autre le modifie ou le supprime au même moment. Le dossier soumis n'est jamais écrasé ni supprimé, et l'autre session reçoit un refus. Difficile à reproduire à la main.
  - *Recette du 17/11 : le dossier soumis n'est jamais écrasé ni supprimé. Mais quand la suppression passe la première, la soumission reçoit une erreur 500 au lieu d'un refus (voir les anomalies du 17/11).*
  - *Recette du 18/11, après correctif : par l'API, 10 lignes budgétaires de 2030 (`nam`) soumises et supprimées en même temps. Suppression toujours acceptée ; la soumission reçoit 404 « Ce dossier n'existe plus » quand la suppression passe la première (3 fois), sinon un refus 400. Aucune erreur 500. Lignes de test supprimées.*

## Phase 2, lot 3 : saisies et calculs

- [x] Nouvelle opération du compte : un libellé de plus de 300 caractères ou une référence de plus de 100 sont bloqués à la saisie. Par appel direct à l'API : refus 400 avec un message clair.
- [x] Opération du compte avec un montant nul ou négatif : refus « Le montant doit être positif ». Un très grand montant est accepté, sans plafond.
- [x] Rejet d'une opération, rejet d'une liquidation et refus de dépassement : un motif de plus de 500 caractères est bloqué à la saisie, et refusé par l'API.
- [x] Saisie d'une liquidation : bénéficiaire (300), pièces (255) et observation (2000) sont bloqués à la saisie.
- [x] Approuver une liquidation avec un bénéficiaire de 300 caractères : le débit apparaît dans le relevé avec un libellé tronqué par « … », sans erreur.
  - *Recette du 17/11 : approuvée sans erreur ; le débit a un libellé de 300 caractères, sans « … » : le libellé est désormais le bénéficiaire seul, qui tient dans la limite.*
- [x] Par l'API, soumettre ou valider plus de 100 éléments : refus indiquant le maximum.
- [x] Cycle normal inchangé : saisie, soumission et validation d'une opération ; saisie, validation et approbation d'une liquidation avec débit automatique.
  - *Recette du 09/11 : revalidé après correctif (saisie, soumission, rejet TGE d'une opération ; création, modification, suppression par l'API).*

## Phase 2, lot 6 : refus au journal d'audit

- [x] En CDFM, appeler un endpoint réservé à un autre rôle : 403, et le journal montre `ACCESS_DENIED`, `FAILED`, avec l'utilisateur et le chemin.
- [x] Avec un utilisateur d'une direction, ouvrir un dossier d'une autre direction : 403 et `ACCESS_DENIED`.
- [x] En CDFM, tenter `PATCH /api/liquidations/{id}/statut?statut=C4A`, puis un changement hors circuit sur une ligne budgétaire : refus, et le journal montre `TRANSITION_DENIED` avec le dossier et « X vers Y ». Refaire sur un lot : l'entrée reste alors que le lot est annulé.
- [x] Appeler un endpoint sans être connecté : le 401 n'ajoute rien au journal.
- [x] Écran Audit, en auditeur : filtrer par « Accès refusé », « Transition refusée », `FAILED` et « Sécurité ». Libellés et badges s'affichent.
  - *Recette du 09/11 : filtres serveur `ACCESS_DENIED`, `TRANSITION_DENIED`, `FAILED` et entité `SECURITE` conformes ; libellés et badges de l'écran non vérifiés.*
  - *Recette du 17/11 : libellés « Accès refusé », « Transition refusée », « Sécurité », badge « Erreur » conformes. Voir l'anomalie de la réponse en retard.*
- [x] URL avec des caractères spéciaux (`%0A`, accents) sur un endpoint refusé : le chemin enregistré ne contient ni saut de ligne ni texte brut.

## Phase 2, lot 7 : prestataire désactivé

- [x] Créer un brouillon « Prestation externe » avec le prestataire A, puis désactiver A. Une nouvelle liquidation ne propose plus A.
- [x] Par l'API, créer une liquidation avec A : refus « Ce prestataire est désactivé : il ne peut pas être choisi pour cette liquidation. »
- [x] Modifier le brouillon qui garde A (montant, observation) : l'enregistrement réussit. Le soumettre, le valider et l'approuver : aucun blocage.
  - *Recette du 09/11 : modification du brouillon qui garde le prestataire désactivé : OK ; soumission, validation et approbation non faites (débit réel du compte).*
  - *Recette du 17/11 : modifié (montant, observation), soumis, validé et approuvé sans blocage (LQ-2028-0009).*
- [x] Par l'API, modifier un brouillon en lui donnant un autre prestataire désactivé : refus.

## Phase 2, lot 8 : durcissements restants

- [x] Avec un compte cumulant saisie et validation, tenter de valider ou d'approuver sa propre liquidation, puis sa propre opération du compte : refus 400, et l'écran Audit montre une ligne FAILED « Propre dossier refusé ».
  - *Recette du 17-18/11 : refus 400 ; l'écran Audit montre « Propre dossier refusé », Erreur, pour la liquidation, la ligne et l'aménagement.*
- [x] Rejeter une liquidation en C3B, C4B et C4R avec un motif : le motif s'affiche. Par l'API, une validation qui envoie un motif ne le stocke pas.
  - *Recette du 17-18/11 : motifs affichés dans le détail (C3B, C4B à l'écran par `pdg`, C4R) ; une validation envoyée avec un motif ne le stocke pas.*
- [x] Par l'API, créer une liquidation de type prestation externe avec un bénéficiaire : aucun bénéficiaire n'est enregistré.
- [x] Par l'API, envoyer un montant `1000.9` sur une liquidation ou une opération : 400 « Le montant doit être un nombre entier de FCFA, sans décimales. ». La saisie normale reste acceptée.
- [x] `GET /api/liquidations?sort=nimportequoi` répond 200 au lieu de 500.
- [x] Ouvrir le compte de réserve d'un exercice sans mouvement : solde 0 et relevé vide, aucune ligne créée en base. Saisir une opération : le compte est créé.
  - *Recette du 18/11 : non fait : chaque exercice créé depuis l'application reçoit le report du solde, donc une première opération. Il faudrait clôturer 2029 avec un solde nul et créer 2030.*
  - *Recette du 18/11 (après-midi) : 2030 créé sans report (solde nul de 2029) : solde 0, relevé vide, aucun compte en base. Une opération saisie par `chef_consignation` crée le compte, puis supprimée : le compte 2030 reste, vide (solde 0, aucune opération).*
- [x] Modifier puis supprimer un brouillon de liquidation et d'opération : le journal montre les montants avant et après, puis la référence et le montant à la suppression.
- [x] Rejeter une opération et une liquidation avec motif depuis l'écran : le rejet fonctionne, le motif s'affiche, et l'URL de la requête ne le contient plus (onglet Réseau).
  - *Recette du 18/11 : motif dans le corps de la requête, pas dans l'URL ; affiché dans le détail.*
- [x] Parcours complet C1 à C4A, avec un solde suffisant puis insuffisant (mise en attente du TGE) : comportement identique à avant.

## Phase 3, lot 2 : clôture d'exercice

- [x] Avec `dam`, créer un exercice d'année postérieure alors qu'un autre est ouvert : l'ancien passe clos avec sa date de clôture, ses trimestres sont clôturés, le solde du compte de réserve est reporté. Le journal montre `CLOSE_EXERCICE` et `CREATE`.
  - *Recette du 15/11 : fait depuis l'écran « Exercices budgétaires » (2027) ; 2026 affiché « Clos », « Au : 15/11/2026 ».*
- [x] Créer un exercice d'année inférieure ou égale à celle de l'exercice ouvert : message d'erreur, rien n'est créé ni clos.
- [x] Modifier le libellé ou la date d'ouverture : le journal `UPDATE` montre l'avant et l'après.
- [x] Le formulaire de modification n'affiche plus la date de clôture.
- [x] Par l'API : `PUT` avec un statut différent (repasser un exercice clos à ouvert), changement d'année d'un exercice qui a ses trimestres, exercice qui se référence lui-même : refus clair.
- [x] Par l'API, avec un profil qui n'a pas `exercice:display` (CDFM, par exemple) : `POST` et `PUT` répondent 403.

## Changement de profil actif

Avec un compte OD qui a le rôle additionnel OP (`dam`), et un compte à un seul profil.

- [x] Connexion de `dam` : il arrive sur le profil OD. L'en-tête affiche le profil actif et propose « Passer au profil … ». Un compte à un seul profil n'a pas cette entrée.
  - *Recette du 17/11 : en-tête « Ordonnateur Délégué », « Passer au profil Ordonnateur Principal » ; absent pour `nam`.*
- [x] En OD : il vise une ligne D2→D3A et un dossier C2→C3A. L'adoption et l'approbation ne lui sont pas proposées, et aucun raccourci D2→D4A ni C2→C4A n'existe.
- [x] Il passe au profil OP : un toast s'affiche, il revient au tableau de bord, et la sidebar et le libellé du profil changent. Il adopte la ligne D3A→D4A et approuve le dossier C3A→C4A.
- [x] Un double clic sur « Passer au profil … » n'envoie qu'un seul appel.
  - *Recette du 17/11 : un seul POST `/auth/profil-actif`.*
- [x] Journal d'audit : chaque action montre le profil sous lequel elle a été faite (colonne « Profil », export CSV et impression). Le changement de profil apparaît en `PROFILE_SWITCH`.
  - *Recette du 17-18/11 : colonne « Profil » à l'écran, dans l'export CSV et dans l'impression complète ; 47 lignes `PROFILE_SWITCH` dans l'export.*
- [x] Par l'API : `POST /api/auth/profil-actif` avec un profil que le compte ne détient pas, ou avec le profil déjà actif : refus 400, et une ligne FAILED au journal.
- [x] L'administrateur retire le rôle additionnel de `dam` pendant que celui-ci travaille en OP : à l'action suivante, la session est refusée.
- [x] Rôle principal désactivé : la connexion est refusée avec le message habituel, et le journal montre un échec, pas de « connexion réussie ».
- [x] Mon compte : il affiche le profil actif et le rôle principal.
  - *Recette du 17/11 : « Profil actif : Ordonnateur Principal », « Rôle principal : Ordonnateur Délégué ».*

## Permissions dédiées du budget

À faire après régénération de la base (`init.sql` modifié).

- [x] CDFM : il soumet une ligne D1 à l'OD, et il modifie et supprime une ligne D1.
- [x] ADAM : il modifie une ligne D1, mais n'a pas le bouton « Soumettre à l'OD ». Il saisit quand la saisie est fermée.
- [x] Agent de direction : il soumet une ligne D0 en D1, puis ne peut ni la modifier ni la supprimer. Quand la saisie est fermée, il est bloqué.
- [x] ADMIN : il n'est plus exempté de la saisie fermée.
  - *Recette du 17/11 : plus aucune exemption par rôle dans le code (seule `saisie:hors-delai` compte, que l'ADMIN ne peut pas recevoir) ; création d'une ligne par `admin` : 403.*
- [x] CDFM, sélection mêlant des lignes D0 et D1 : vérifier le comportement, le serveur refuse les D1 envoyées vers D1.

## Phase 5, lot 5 : nettoyages

- [x] Élaboration : imprimer l'état des prévisions ouvre la fenêtre et lance l'impression.
  - *Recette du 17/11 : fenêtre ouverte avec l'état de l'exercice 2028, impression lancée.*
- [x] Écran Utilisateurs : modifier le profil, le rôle et le rôle additionnel d'un compte fonctionne toujours.
  - *Recette du 17/11 : poste, rôle principal et délégation de `recette3` modifiés en une fois.*
- [x] Prestataires : un refus de suppression ou de modification d'identité affiche le message habituel, et une ligne FAILED apparaît au journal.
  - *Recette du 17/11 : ligne FAILED au journal, mais aucun message à l'écran et la fenêtre de suppression reste ouverte (voir les anomalies du 17/11).*
  - *Recette du 18/11, après correctif : à l'écran (`nam`), suppression de COMPUTER PLUS : la fenêtre se ferme, le message du serveur s'affiche (« utilisé dans un dossier de liquidation soumis… »), le prestataire reste ; ligne FAILED au journal.*

## Phase 5, lot 4 : nomenclature

À faire après régénération de la base (`init.sql` modifié).

- [x] En ADAM ou CDFM : l'écran Nomenclature affiche les boutons d'écriture. En OD, OP ou agent de direction : boutons masqués, et un appel direct en écriture répond 403.
  - *Recette du 09/11 : serveur : écriture refusée (403) pour OD et agent de direction ; boutons à l'écran non vérifiés.*
  - *Recette du 17/11 : « Nouvel article » pour `nam`, aucun bouton d'écriture pour `dam` ; `pdg` reçoit 403 en écriture.*
- [x] Activer une version vide : refus avec message.
  - *Recette du 17/11 : « Impossible d'activer une version sans élément de nomenclature. »*
- [x] Créer un élément avec un parent d'une autre version, un niveau incohérent ou un code de plus de 20 caractères : refus. Supprimer un article qui a des paragraphes : refus.
  - *Recette du 09/11 : code de plus de 20 caractères et niveau incohérent refusés ; parent d'une autre version non testé ; suppression d'un article refusée, mais pour « version active ».*
  - *Recette du 17/11 : parent d'une autre version refusé ; dans une copie en brouillon, article avec paragraphes refusé « a des éléments enfants ».*
- [x] Saisir une ligne budgétaire sur un élément d'un brouillon, d'une version archivée, ou sur un article ou un paragraphe : refus.
  - *Recette du 09/11 : saisie sur un article refusée ; brouillon et version archivée non testés.*
  - *Recette du 17/11 : brouillon et version archivée (passée en base) refusés « n'appartient pas à la version active » ; paragraphe refusé. Versions de test supprimées ensuite.*
- [x] Journal : avant et après d'une modification d'élément.
  - *Recette du 17/11 : « avant : … libellé=Fournitures de carburant et lubrifiants … ; après : … (recette) ».*

## Phase 5, lot 3 : prestataires

- [x] Supprimer un prestataire jamais utilisé : il disparaît de la liste et n'est plus proposé.
- [x] Supprimer un prestataire porté par un brouillon, puis par un dossier soumis : refus, avec invitation à le désactiver.
- [x] Modifier un prestataire porté par un dossier soumis : identité en lecture seule ; adresse, téléphone, email et état restent modifiables. Le bouton activer/désactiver de la liste fonctionne.
  - *Recette du 09/11 : identité verrouillée, téléphone modifiable : OK par l'API ; bouton activer/désactiver de la liste non vérifié à l'écran.*
  - *Recette du 17/11 : dénomination et identifiant fiscal en lecture seule ; bouton désactiver puis activer de la liste conforme.*
- [x] Créer un prestataire avec un identifiant fiscal déjà pris : message clair. Créer deux prestataires individuels sans identifiant fiscal : accepté.
- [x] Saisie d'une liquidation : seuls les prestataires actifs sont proposés, triés par nom.
- [x] Journal d'audit : avant et après d'une modification de prestataire.

## Phase 5, lot 2 : création et modification d'un compte

- [x] Créer un OD avec la délégation OP : le compte et ses rôles sont créés, l'email part.
  - *Recette du 17/11 : `recette3` créé (OD + OP), email reçu dans MailHog. Compte désactivé ensuite.*
- [x] Créer un compte avec une combinaison refusée (CDFM avec OD, ADMIN avec un autre rôle) : message du serveur, fenêtre ouverte, aucun compte créé et aucun email.
  - *Recette du 09/11 : serveur : refus de CDFM + OD, aucun compte ni email ; fenêtre non vérifiée à l'écran.*
  - *Recette du 17/11 : « Séparation des tâches… » dans la fenêtre, restée ouverte ; aucun compte, aucun email.*
- [x] Modifier en une seule fois le profil, le rôle principal et les délégations. Avec une combinaison refusée : rien n'est modifié, pas même le profil.
- [x] Passer un compte en ADMIN en décochant ses délégations : accepté.
  - *Recette du 17/11 : accepté.*
- [x] Un seul rôle additionnel : cocher un second rôle remplace le premier. Par l'API, deux rôles additionnels sont refusés avec « Un compte ne peut avoir qu'un seul rôle additionnel. ».
  - *Recette du 09/11 : serveur : deux rôles additionnels refusés avec le bon message ; comportement des cases à cocher non vérifié.*
  - *Recette du 17/11 : cocher TGE après OP décoche OP.*
- [x] Un changement de rôle coupe la session de l'agent concerné.

## Phase 5, lot 1 : exports CSV

- [x] Exporter le reporting et le journal d'audit, puis les ouvrir dans Excel : accents et colonnes comme avant.
  - *Recette du 17-18/11 : fichiers vérifiés hors Excel : UTF-8 avec BOM, séparateur `;`, 12 colonnes (reporting) et 10 (journal) sur toutes les lignes, accents intacts. Export complet du journal très lent (voir les anomalies).*
- [x] Une activité ou un détail qui commence par `=` s'affiche précédé d'une apostrophe, sans être calculé. Un montant négatif reste un nombre.
  - *Recette du 17/11 : `"'=SOMME(1;2) recette CSV"` dans le reporting ; aménagements négatifs exportés en nombres (`-148800000`).*

## Phase 4, lot 4 : durcissements IAM

- [x] Ajouter, modifier et retirer des rôles additionnels sur un compte fonctionne. Un rôle passé en principal disparaît des additionnels.
- [x] Création d'un compte : une direction ou un poste désactivé n'est plus proposé. Sur un compte qui y est rattaché, il reste affiché avec la mention « (désactivée) » ou « (désactivé) ».
  - *Recette du 17/11 : DCM et INF désactivés pour l'essai, absents des listes ; « DCM … (désactivée) » et « Informaticien (désactivé) » sur les comptes rattachés. Réactivés ensuite.*
- [x] Nom, prénom et matricule : saisie bloquée à 100, 150 et 50 caractères.
  - *Recette du 17/11 : `maxlength` 100, 150 et 50.*
- [x] Recherche d'un compte ou d'un utilisateur du journal avec `%` ou `_` : ces caractères sont cherchés tels quels.
- [x] Écran Audit : le filtre de statut (Succès, Erreur, tous) fonctionne ; l'export et l'impression du journal complet aussi.
  - *Recette du 09/11 : filtre de statut conforme côté serveur (SUCCESS + FAILED = total) ; export et impression non vérifiés.*
  - *Recette du 17-18/11 : filtre conforme ; export (1 469 lignes) et impression complète (1 471 entrées) aboutissent, mais en plusieurs minutes (voir les anomalies).*

## Phase 4, lot 3 : rôles inactifs

- [x] Désactiver un rôle métier : un titulaire déjà connecté perd ses droits à sa prochaine action, et son menu se met à jour au rechargement.
  - *Recette du 09/11 : serveur : session du titulaire coupée à l'action suivante ; mise à jour du menu non vérifiée.*
  - *Recette du 17/11 : rôle principal (ATGE) puis rôle du profil actif (TGE de `recette2`) désactivés : action suivante en 401, retour à la connexion ; à la reconnexion, le profil inactif n'est plus proposé. Rôles réactivés.*
- [x] Écran Utilisateurs : un rôle inactif n'est plus proposé à la création ni en rôle additionnel. Sur un compte qui le détient déjà, il reste affiché.
  - *Recette du 17/11 : ATGE absent de la création et des délégations, affiché sur le compte `atge`.*
- [x] Désactiver le rôle ADMIN, ou lui retirer `user:write` ou `role:write` : refus avec message, et ligne au journal.

## Phase 4, lot 2 : email et journal IAM

- [x] Modifier un utilisateur : l'email est grisé, marqué « Non modifiable », et l'enregistrement réussit.
  - *Recette du 17/11 : email en lecture seule « Non modifiable », enregistrement réussi.*
- [x] Par l'API, `PUT` d'un utilisateur avec un autre email : refus clair.
- [x] Journal d'audit (auditeur) : l'avant et l'après apparaissent pour une modification de profil, de rôle principal, de rôles additionnels et de direction.
- [x] Tenter d'agir sur son propre compte, de cumuler des rôles incompatibles ou d'ajouter une permission métier au rôle ADMIN : une ligne `IAM_SAFEGUARD_DENIED` en FAILED apparaît, avec le motif et la cible.

## Phase 4, lot 1 : non-cumul des rôles

- [x] Rôles et accès : ajouter `liquidation:validate` au rôle CDFM est refusé, avec un message qui nomme les deux permissions. Ajouter `user:read` au rôle OD est refusé. `audit:read` et `menu:supervision` sont refusés sur tout rôle.
- [x] Utilisateurs : un compte CDFM avec le rôle additionnel OD, ou CDCF avec TGE, est refusé. Un compte OD avec le rôle additionnel OP est accepté.
- [x] Changer le rôle principal d'un compte vers un rôle qui crée un cumul avec ses rôles additionnels : refus.

## Phase 3, lot 8 : durcissements restants

- [x] Rejeter une ligne en D3B ou D4B avec un motif : le motif s'affiche, et l'URL de la requête ne le contient plus (onglet Réseau). Sans motif ou avec plus de 500 caractères : refus.
  - *Recette du 17/11 : motifs enregistrés (D3B, D4B) ; sans motif : « Le motif de rejet est obligatoire. » ; 501 caractères refusés ; le service Angular envoie le motif dans le corps.*
- [x] Viser ou soumettre une ligne sans la rejeter : aucun motif n'est enregistré.
  - *Recette du 17/11 : visa D2→D3A envoyé avec un motif : rien d'enregistré (journal « D2 -> D3A » sans motif).*
- [x] Par l'API, lot de plus de 100 lignes : refus indiquant le maximum.
- [x] Saisie en lot avec une ligne invalide : message précis, aucune ligne créée.
- [x] Agent de direction : il supprime une ligne D0 de sa direction, mais pas une ligne D1. Le CDFM supprime une ligne D1.
- [x] Ligne sans trimestre, par l'API : refus. Quantité ou prix démesuré : message « montant trop élevé », pas d'erreur 500.
- [x] Aménagement : la création, l'approbation et le rejet figurent au journal, avec le montant et le motif. Une quantité négative en réaffectation est refusée.
  - *Recette du 09/11 : création, approbation et rejet tracés avec montant et motif (journal) ; quantité négative en réaffectation non testée.*
  - *Recette du 17/11 : réaffectation avec une quantité négative refusée « …positifs ou nuls ».*
- [x] Modifier puis supprimer une ligne : le journal montre les montants avant et après, puis le montant supprimé.
- [x] Totaux d'une direction : les brouillons D0 des autres directions n'y figurent pas.
  - *Recette du 17/11 : D0 de DSIT compté pour `user_di`, absent pour `user_dam` et `nam`.*
- [x] Ouvrir et fermer la saisie fonctionne toujours. Par l'API, un corps sans `ouvert` est refusé.
- [x] Libellé d'exercice limité à 100 caractères, activité à 255.

## Phase 3, lot 7 : exercice clos, trimestres et saisie fermée

- [x] Sur un exercice clos : créer, modifier, supprimer ou faire avancer une ligne, créer ou approuver un aménagement. Tout est refusé avec un message. Rejeter une ligne (D3B, D4B) ou un aménagement reste possible.
  - *Recette du 15/11 : par l'API, 10 refus sur 10 ; rejet d'une ligne D2→D3B et d'un aménagement possibles. Rejet D3A→D4B non testé (aucune ligne en D3A).*
- [x] Saisie fermée : un compte de direction ne peut ni créer, ni modifier, ni soumettre D0→D1, seul ou en lot. ADAM et CDFM le peuvent.
- [x] Créer un exercice : les trimestres jamais ouverts de l'ancien exercice passent aussi à « clôturé », et le report du solde fonctionne.
  - *Recette du 15/11 : T2 ouvert, T3 et T4 jamais ouverts : tous clôturés.*
- [x] Ouvrir un trimestre alors qu'un autre est ouvert : refus. Deux ouvertures simultanées : une seule réussit.
  - *Recette du 15/11 : refus vérifié en 2026 et en 2027. Simultanéité testée par deux ouvertures du même trimestre (une réussit, l'autre est refusée), pas de deux trimestres différents : voir l'anomalie sur l'ordre d'ouverture.*
- [x] Créer une ligne avec un trimestre clôturé ou d'une autre année : refus.
- [x] Une ligne D0 ou D1 qui porte un trimestre clôturé ne peut être modifiée qu'en le retirant.
  - *Recette du 15/11 : testé sur une ligne D1 (le CDFM crée directement en D1).*
- [x] Réaffectation vers une ligne d'un trimestre clôturé : refus à la soumission et à l'approbation.
- [x] Saisie d'une liquidation et clôture du trimestre au même moment : soit le dossier bloque la clôture, soit il est refusé parce que le trimestre est clos. Difficile à reproduire à la main.
  - *Recette du 15/11 : non testé.*
  - *Recette du 18/11 : T2 2028 : la clôture aboutit, la saisie est refusée « le trimestre T2 est clôturé ».*

## Phase 3, lot 6 : agent de direction et D1→D2

- [x] Un compte de direction crée une ligne D0, la saisit en D1, puis ne voit plus les boutons modifier, supprimer et soumettre sur cette ligne.
  - *Recette du 17/11 : ligne créée et passée en D1 par l'API (`user_dam`), écran : seul « Détail » reste.*
- [x] Par l'API, même compte : modifier, supprimer ou soumettre cette ligne D1 répond 403 avec un message clair, et le refus figure au journal.
- [x] Le CDFM modifie, supprime et soumet une ligne D1 en D2 comme avant.
- [x] L'agent DAM ne peut pas soumettre une ligne D1 en D2.

## Phase 3, lot 5 : son propre dossier, côté budget

- [x] USER_DIRECTION, ADAM et CDFM saisissent, modifient et suppriment leurs lignes comme avant.
  - *Recette du 17/11 : CDFM à l'écran (saisie, modification, suppression) ; ADAM et agent de direction par l'API.*
- [x] Par l'API, avec `dam` (qui n'a pas `budget:create`) : créer, modifier ou supprimer une ligne répond 403.
- [x] Avec un compte de test cumulant saisie (`budget:create`) et validation, créer une ligne, puis tenter de la valider ou de l'adopter, seule ou en lot : refus affiché à l'écran, et le journal montre une ligne FAILED. Le rejet de cette ligne passe.
  - *Recette du 17-18/11 : `recette1` : visa et adoption refusés, seule ou en lot ; refus affiché à l'écran ; FAILED au journal ; rejet passé.*
- [x] Un aménagement créé par un compte ne peut pas être approuvé par ce même compte, mais il peut être rejeté. Le refus s'affiche et figure au journal.
  - *Recette du 17-18/11 : approbation refusée (message à l'écran, FAILED au journal), rejet passé.*
- [x] Parcours normal : ligne saisie par CDFM, validée puis adoptée par `dam` ; aménagement soumis par CDFM, approuvé par `dam`.

## Phase 3, lot 4 : clôture de trimestre

- [x] Clôturer un trimestre qui a un dossier en C1, C2, C3A ou C4T : refus indiquant le nombre de dossiers, sans nom de profil.
  - *Recette du 15/11 : « Clôture impossible : 4 dossier(s) de liquidation du trimestre T1 sont encore en cours. »*
- [x] Rejeter ou terminer ces dossiers, puis clôturer : le reliquat passe au trimestre suivant, le total annuel ne change pas, et le journal montre une entrée par ligne reportée.
  - *Recette du 15/11 : 17 lignes reportées de T1 vers T2, total annuel adopté inchangé (81 682 425 000), 17 entrées `REPORTER` et une entrée `CLOTURER` au journal.*
- [x] Destination dont l'activité ne diffère que par la casse ou les espaces : le montant s'ajoute à la ligne existante, sans doublon.
- [x] Destination qui existe en D1 ou rejetée : le report crée une nouvelle ligne D4A et ne touche pas à cette ligne.
  - *Recette du 15/11 : cas D1, D3B et D4B.*
- [x] Clôturer alors que le trimestre suivant est déjà clos : refus.
  - *Recette du 15/11 : non exécuté : le cas suppose d'ouvrir les trimestres dans le désordre et laisse l'exercice bloqué (voir les anomalies). Depuis la correction du 15/11, l'ouverture dans le désordre est refusée : le cas ne peut plus se produire depuis l'application.*
  - *Recette du 17/11 : sans objet : l'ouverture dans le désordre est refusée, le cas ne peut plus se produire.*
- [x] Deux clôtures simultanées du même trimestre : le reliquat n'est reporté qu'une fois. Difficile à reproduire à la main.
  - *Recette du 15/11 : deux requêtes en parallèle : une réussit, l'autre reçoit « Ce trimestre est déjà clôturé définitivement. ».*

## Phase 3, lot 3 : verrous sur les lignes budgétaires

- [x] Parcours normal : modifier, supprimer, soumettre et viser des lignes, seules et en lot, fonctionne comme avant.
  - *Recette du 17/11 : modification, suppression, soumission seule et en lot, visa ; visa en lot couvert par le même appel que la soumission en lot.*
- [x] Deux onglets sur une même ligne : changer son statut dans le premier, puis le modifier ou le supprimer dans le second. Le second appel est refusé par le contrôle de statut.
  - *Recette du 17/11 : ligne passée en D2, puis modification et suppression depuis une autre session : refus « Seules les lignes en brouillon (D0) ou saisies (D1)… ».*
- [x] Deux sessions, lots de lignes qui se croisent, lancés en même temps : les deux aboutissent ou l'un est refusé proprement, sans erreur 500. Difficile à reproduire à la main.
  - *Recette du 17/11 : un lot aboutit, l'autre est refusé proprement (400), sans 500.*

## Clôtures à plusieurs visas (chantier du 15/11)

Avant de commencer : base créée depuis `init.sql`, backend redémarré (la table `visas_cloture` est créée au démarrage). Comptes : `nam` (CDFM), `tge` (TGE), `dam` (OD).

Écran et permissions

- [x] Le menu « Clôtures » apparaît pour `nam`, `tge` et `dam`, pas pour les autres comptes. L'onglet « Ouverture des trimestres » a disparu de l'écran d'aménagement.
  - *Recette du 15/11 : menu vu pour `nam`, `tge` et `dam` ; absent pour `user_di`, et `pdg`, `chef_consignation`, `nimon`, `user_di` reçoivent 403 par l'API ; l'OD n'a plus que l'onglet « Validation OD » dans l'aménagement.*
- [x] `nam` ne voit que les boutons de visa « budget », `tge` que le visa « compte » de l'exercice, `dam` que l'ouverture et les clôtures.
- [x] Par l'API : `nam` ne peut ni clôturer ni poser le visa « compte » ; `tge` ne peut pas poser le visa « budget » ; `dam` ne peut poser aucun visa (403).
  - *Recette du 15/11 : 8 refus 403 sur 8, dont le retrait par `tge` du visa de `nam`.*
- [x] Écran « Rôles et accès » : ajouter `cloture:visa-budget` au rôle OD est refusé (non-cumul avec `trimestre:write`).
  - *Recette du 15/11 : par l'API (compte `admin`) : 4 refus « Séparation des tâches » sur 4 (visa au rôle OD, clôture aux rôles CDFM et TGE), rôles inchangés. Non vérifié à l'écran.*

Trimestre

- [x] Avec `dam`, clôturer le trimestre ouvert sans visa : refus « le visa du Chef Division Finances et Matériel manque ». Le bouton est grisé à l'écran.
  - *Recette du 15/11 : refus vérifié par l'API ; bouton grisé vu sur l'exercice, pas sur le trimestre.*
- [x] Créer une ligne budgétaire en D1 sur le trimestre ouvert, puis avec `nam` viser la clôture : refus citant « 1 ligne(s) budgétaire(s) ». Même essai avec une liquidation en C1 et avec un aménagement en attente.
  - *Recette du 15/11 : « 2 ligne(s) budgétaire(s) », puis « 1 liquidation(s), 1 aménagement(s) ».*
- [x] Terminer ou rejeter ces dossiers, puis viser : le visa s'affiche avec le nom et la date. Le journal montre `VISA_CLOTURE`.
- [x] Retirer le visa avec `nam` : il disparaît, le journal montre `RETRAIT_VISA_CLOTURE`. Le reposer.
- [x] Visa posé, créer une nouvelle liquidation sur le trimestre : la saisie reste possible (le visa ne gèle rien), mais la clôture par `dam` est refusée pour dossier en cours.
- [x] Dossier terminé : la cloche de `dam` montre « Trimestre visé, prêt à être clôturé ». La clôture demande de retaper « T1 » ; elle aboutit et reporte les reliquats comme avant.
  - *Recette du 15/11 : T1 et T2 clôturés depuis l'écran ; 2 lignes reportées à chaque clôture, total adopté inchangé (107 000 000).*
- [x] Ouvrir T3 alors que T2 n'a jamais été ouvert : refus (ordre des trimestres).

Exercice

- [x] Avec `dam`, créer un exercice alors qu'un autre est ouvert : bouton « Nouvel exercice » grisé à l'écran ; par l'API, refus « clôturez-le avant de créer le suivant ».
- [x] Clôturer l'exercice sans visa, puis avec un seul des deux visas : refus nommant le visa manquant.
- [x] Une opération du compte en FR1 ou FR2 : le visa de `tge` est refusé, celui de `nam` est accepté. Une liquidation en C2 : l'inverse. Un dépassement en C4T : les deux sont refusés.
- [x] Un trimestre encore ouvert, les deux visas posés : la clôture est refusée « le trimestre T… est encore ouvert ».
- [x] Tout vidé, les deux visas posés, aucun trimestre ouvert : la cloche de `dam` montre « Exercice visé, prêt à être clôturé ». La clôture demande de retaper l'année ; l'exercice passe « Clos », ses trimestres jamais ouverts sont clôturés, le journal montre `CLOSE_EXERCICE`. Le solde n'est pas encore reporté.
  - *Recette du 15/11 : exercice 2027 clos depuis l'écran, T3 et T4 clôturés d'office ; la cloche « Exercice visé, prêt à être clôturé » a été vue ensuite sur 2028, les deux visas posés puis retirés.*
- [x] Créer l'exercice suivant : le relevé du nouveau compte montre « Report du solde de l'exercice AAAA », le journal `REPORT_SOLDE`. Une année inférieure ou égale à celle du dernier exercice est refusée.
  - *Recette du 15/11 : exercice 2028 créé depuis l'écran ; 30 970 000 reportés en crédit ; années 2025 et 2027 refusées.*
- [x] Un visa posé sur un exercice clos ou un trimestre clôturé ne peut plus être retiré.

Défauts relevés à l'écran pendant cette recette, corrigés le 15/11 et revérifiés après redémarrage (état des clôtures chargé en 1,7 s au lieu de 8 ; liste positionnée sur l'exercice ouvert ; « Ouvrir le trimestre » sur le seul T1 ; exercices du plus récent au plus ancien) : chargement de l'écran « Clôtures » lent, environ 8 secondes sur la base distante (une quarantaine de requêtes, ramenées à une douzaine) ; liste des exercices positionnée sur le mauvais exercice ; bouton « Ouvrir le trimestre » proposé sur tous les trimestres jamais ouverts ; exercices listés sans ordre (le plus récent d'abord désormais).

État de la base de dev après cette recette : exercices 2026 et 2027 clos, exercice 2028 ouvert sans aucun trimestre ouvert, solde reporté de 30 970 000.

Corrections issues de la revue de code et de l'audit de sécurité du 15/11, à recetter après redémarrage du backend :

- [x] Poser un visa avec un compte, lui donner ensuite la clôture hors application (ou utiliser un compte à deux profils) : la clôture est refusée « Celui qui vise ne clôture pas ».
  - *Recette du 15/11 : non testé sur l'application : le non-cumul empêche de créer un tel compte, il faudrait modifier la base. Couvert par un test unitaire.*
  - *Recette du 17/11 : visa de `dam` inséré en base sur T2 2028 : « Clôture impossible : vous avez posé un visa pour le trimestre T2. Celui qui vise ne clôture pas. », `CLOTURE_DENIED` au journal. Retrait du visa d'un autre (inséré en base) : « Seul l'auteur d'un visa peut le retirer. », `VISA_CLOTURE_DENIED`. Visas de test supprimés.*
- [x] Clôturer sans visa, retirer le visa d'un autre, viser avec un dossier en cours : le journal d'audit montre `CLOTURE_DENIED` ou `VISA_CLOTURE_DENIED`, en échec.
  - *Recette du 15/11 : `CLOTURE_DENIED` (trimestre et exercice) et `VISA_CLOTURE_DENIED` vus au journal, en échec. Le retrait du visa d'un autre n'a pas pu être rejoué (un seul compte par visa), il est couvert par un test unitaire.*
- [x] Parcours normal inchangé : visa, clôture d'un trimestre, clôture de l'exercice, création du suivant.
  - *Recette du 15/11 : visa puis clôture de T1 2028 : 2 lignes reportées, total adopté inchangé (158 000 000). La clôture de l'exercice 2028 n'a pas été rejouée, pour le laisser ouvert.*
  - *Recette du 18/11 : T2 2028 visé et clôturé ; exercice 2028 visé (CDFM, TGE) et clos, T3 et T4 clôturés d'office ; 2029 créé avec le report du solde.*
- [x] Deux créations d'exercice simultanées, création d'un dossier pendant une clôture : une seule création aboutit, le dossier est compté ou refusé. Difficile à reproduire à la main.
  - *Recette du 15/11 : création d'une ligne sur T1 et clôture de T1 lancées ensemble : la clôture aboutit, la ligne est refusée (« T1 est clôturé »). Deux créations d'exercice simultanées non rejouées (un exercice est ouvert).*
  - *Recette du 18/11 : deux créations de 2029 en parallèle : une réussit, l'autre reçoit « …2029 existe déjà. »*

## Pièces justificatives (fichiers joints aux liquidations)

Comptes : `nam` (CDFM, saisie), `dam` (OD, lecture). Préparer un PDF, une photo JPEG, une image PNG, un fichier de plus de 5 Mo et un fichier texte renommé en `.pdf`. Toutes les pièces sont facultatives ; une pièce ajoutée exige son numéro. Observation : facultative, sans longueur minimale (vérifié le 18/11 : 1 et 2 caractères acceptés).

- [x] Nouvelle liquidation sans aucune pièce : l'enregistrement passe.
  - *Recette du 18/11 : sur un environnement temporaire (ligne adoptée et T1 2030 ouvert, défaits ensuite) : bouton actif sans pièce ; création par l'API sans fichier acceptée.*
- [x] Nouvelle liquidation : seule la liste « Ajouter une pièce » est affichée. Ajouter une pièce (numéro et fichier), enregistrer. Le détail montre la pièce, numéro et fichier, en lecture seule.
  - *Recette du 18/11 : sur un environnement temporaire (ligne adoptée et T1 2030 ouvert, défaits ensuite) : facture FAC-CREA-1 avec une image PNG, créée à l'écran ; détail sans champ de saisie.*
- [x] Télécharger chaque fichier depuis le détail : le contenu s'ouvre correctement sur le poste.
  - *Recette du 18/11 : contenu identique à l'original (SHA-256) ; pièce jointe, `no-store`, `nosniff`.*
- [x] Modification du brouillon : les pièces renseignées apparaissent d'emblée. Remplacer le fichier de la facture, retirer celui du bon de livraison, ajouter un bon de commande ; « Annuler » ne change rien, « Enregistrer » applique tout.
  - *Recette du 18/11 : sur un environnement temporaire (ligne adoptée et T1 2030 ouvert, défaits ensuite) : « Annuler » sans effet ; ajout d'un bon de commande (numéro et PDF) et retrait de la facture enregistrés ensemble ; remplacement vérifié par l'API (un seul fichier restant).*
- [x] Bouton ✕ d'une pièce : son numéro et son fichier disparaissent à l'enregistrement.
- [x] Pièce ajoutée sans numéro (ou avec des espaces seuls) : « Enregistrer » reste grisé et le champ le signale. Par l'API : joindre un fichier à une pièce sans numéro, ou vider le numéro d'une pièce qui a un fichier, est refusé (400).
- [x] Refus : fichier de plus de 5 Mo (refusé à l'écran), fichier texte renommé en `.pdf` (refusé par le serveur, message « Format refusé »).
- [x] Liquidation soumise : la modification n'est plus proposée ; le détail permet toujours de télécharger. Par l'API, ajout et retrait refusés (400).
  - *Recette du 18/11 : par l'API, ajout et retrait refusés (400), téléchargement possible. À l'écran (`nam` puis `dam`), liquidation en C2 : seul le bouton « Détail » reste ; détail en lecture seule (numéro et fichier, aucun champ), téléchargement réussi.*
- [x] `dam` (OD) télécharge les fichiers d'une liquidation soumise ; un agent d'une autre direction n'y a pas accès.
  - *Recette du 18/11 : `dam` télécharge (200), ne peut ni ajouter ni retirer (403). Aucun rôle limité à sa direction n'a `liquidation:read` : un agent de direction est refusé (403). Avec `liquidation:read` accordé un moment au rôle Utilisateur de direction (retiré ensuite), sur une liquidation de la DSIT : `user_di` (DSIT) liste et télécharge (200), sans pouvoir ajouter (403) ; `user_dam` (DAM) est refusé (403, « Cette ressource appartient à une autre direction. »).*
- [x] Supprimer un brouillon qui porte des fichiers : les fichiers disparaissent du répertoire de stockage.
- [x] Journal d'audit : « Pièce jointe » (ajout ou remplacement, avec l'ancien nom) et « Pièce retirée » apparaissent sur la liquidation.

## Anomalies relevées pendant la recette du 09/11

- **Régression bloquante (corrigée et vérifiée le 09/11)** : création et modification d'une opération du compte de réserve refusées (« La requête est mal formée. »). Cause : `depassementAutorise` en `boolean` primitif dans `OperationCompteDTO`, que Jackson 3 refuse quand le champ est absent du JSON. Passé en `Boolean`. Même défaut, plus ancien, sur `NomenclatureVersionDTO.nombreElements` (`long`) : création et duplication d'une version de nomenclature impossibles depuis l'écran. Passé en `Long`.
- *(corrigé le 09/11)* Journal, refus des garde-fous IAM : la « Cible » passe par le filtre des chemins d'URL (`RefusAuditRecorder.borner`) et s'affiche « r?le?OD??permission?… ». Elle devrait passer par `bornerTexte`.
- *(corrigé le 09/11 : message neutre « après plusieurs tentatives incorrectes »)* Verrouillage après des codes 2FA faux : la connexion suivante annonce « après plusieurs mots de passe incorrects ».
- *(corrigé le 09/11 : le plus petit des deux décomptes est annoncé)* Codes 2FA : « Il vous reste N essai(s) » ne tient pas compte des mots de passe faux déjà comptés ; après 3 mots de passe faux, le message annonce 4 essais alors que le compte se verrouille au suivant.
- *(corrigé le 09/11 : « Réf. : aucune »)* Journal, suppression d'une opération sans référence : « Réf. : null ».
- Création d'exercice par un profil sans `exercice:display` : un corps invalide renvoie 400 avant le 403 (la validation précède le contrôle de permission). Sans conséquence de sécurité.

## Anomalies relevées pendant la recette du 15/11 (clôtures)

- *(corrigé le 15/11 : refus « Virement impossible : le trimestre T1 de la ligne à créditer est clôturé », à la soumission et à l'approbation ; les lignes des trimestres clôturés ne sont plus affichées dans l'écran d'aménagement, ni en source ni en cible)* **Virement de crédit vers un trimestre clôturé** : un virement de crédit dont la ligne cible porte un trimestre clôturé est accepté à la soumission et à l'approbation (testé : 10 000 FCFA de T2 vers une ligne de T1 clôturé). La réaffectation est bien refusée dans le même cas, pas le virement (`AmenagementRegles.verifierVirementCredit`). Le crédit arrive sur une ligne qui ne peut plus être liquidée.
- *(corrigé le 15/11 : un trimestre ne s'ouvre que si tous ses précédents sont clôturés ; `TrimestreServiceOuvertureTest`)* **Ordre d'ouverture des trimestres non contrôlé** (lecture du code, non exécuté) : `TrimestreService.ouvrir` n'impose pas d'ouvrir T1 avant T2. Si T2 est ouvert puis clôturé avant T1, T1 ne peut plus être clôturé (« le trimestre suivant est déjà clôturé ») et reste ouvert jusqu'à la fin de l'exercice : aucun autre trimestre ne peut alors s'ouvrir.
- *(corrigé le 15/11 : « La liquidation est impossible : le trimestre T1 est clôturé. »)* Liquidation sur un trimestre clôturé : le message dit « Le trimestre T1 n'est pas encore ouvert par l'Ordonnateur Délégué » alors qu'il est clôturé.
- *(corrigé le 15/11 : la fenêtre annonce la clôture définitive, le report du solde et le sort des dossiers en cours)* Création d'un exercice : la fenêtre de confirmation annonce la clôture de l'exercice ouvert, sans dire qu'elle est définitive ni combien de dossiers en cours resteront bloqués (ils ne peuvent plus qu'être rejetés).

Corrections du 15/11 vérifiées par les tests du backend (112 passés, hors `GbufetBackendApplicationTests`) et la compilation du frontend ; à revérifier sur l'application après redémarrage du backend.

État de la base de dev après cette recette : exercice 2026 clos, exercice 2027 ouvert avec T1 ouvert et un solde reporté de 32 070 000. Sauvegarde prise avant les clôtures, hors dépôt (`sauvegardes-sigefe/sigefe_dev_avant_cloture_2026-11-15.dump`).

Comptes jetables `recette1` et `recette2` (direction DSIT) laissés désactivés.

## Anomalies relevées pendant la recette des 17 et 18/11

Corrigées et vérifiées le 18/11 ; détail en fin de ligne. Recette faite sur la base Neon (API, écran, journal, MailHog) et, pour nginx, le profil prod, Spring Boot Admin et la 2FA, sur une pile Docker jetable (images reconstruites, base neuve), démontée ensuite.

- **Erreur 500 sur un brouillon supprimé pendant sa soumission** (liquidation, ligne budgétaire, opération du compte). Une suppression et une soumission lancées ensemble : la suppression passe, la soumission reçoit 500 au lieu d'un refus. Les données restent justes ; en séquence, les réponses sont propres (404, 400). Cause probable : `RowLocker.lock` fait un `refresh` sur une ligne supprimée entre-temps, et l'`EntityNotFoundException` n'est pas traduite. **Corrigé, vérifié** : la cause réelle était une `AssertionFailure` d'Hibernate 7, qui verrouille les tables jointes par des requêtes séparées ; `RowLocker` verrouille désormais par une requête sur la seule table de l'entité, puis la relit (404 si elle a disparu).
- **Prestataires : refus sans message.** Supprimer un prestataire porté par un dossier soumis : le serveur refuse (400, ligne FAILED au journal), mais l'écran n'affiche rien et la fenêtre de suppression reste ouverte. `prestataires.ts` s'en remet à l'intercepteur, qui ne traite pas les 400. Même schéma pour le bouton activer ou désactiver. **Corrigé, vérifié à l'écran** (suppression ; activer ou désactiver suit le même chemin).
- **Journal d'audit : réponse en retard.** Si le chargement initial répond après une recherche filtrée, il écrase le résultat : l'écran montre des lignes non filtrées alors que le filtre reste sélectionné. Reproduit en retardant la première réponse ; arrivé spontanément sur la base distante. **Corrigé**, vérifié à la lecture du code (chaque chargement annule le précédent), pas rejoué à l'écran.
- **Journal d'audit : lenteur.** `AuditLogMapper.toDto` lit l'utilisateur (et son rôle) pour chaque ligne : 100 lignes en 18 s, 500 en 71 s, 1 500 en 268 s sur la base distante. L'export et l'impression du journal complet (environ 1 470 entrées) prennent 3 à 4 minutes, et grandiront avec le journal. **Corrigé, vérifié** : 100 lignes en 1,5 s, 500 en 1,5 s, 1 500 en 3,3 s.
- **nginx : erreurs gardées en cache un an.** Sur les fichiers versionnés (`*.js`, `*.css`, polices), `add_header Cache-Control "public, max-age=31536000, immutable" always` s'applique aussi aux réponses d'erreur. Un refus passager (vu ici : 403 d'une origine CORS non autorisée) reste en cache dans le navigateur, et l'écran reste blanc pour ce poste jusqu'au vidage du cache. **Corrigé, vérifié le 18/11** : nginx de SIGEFE avec la configuration actuelle, devant un faux serveur jetable. Fichier versionné en 200 : cache d'un an ; 404 et 403 : `no-store`.
- *(mineur)* Aménagement : après le refus « propre dossier », la fenêtre de confirmation de l'approbation reste ouverte. **Corrigé, vérifié à l'écran le 18/11** (`dam`, demande en attente et refus du serveur simulés dans le navigateur) : la fenêtre se ferme et le message du refus s'affiche.

État de la base de dev le 18/11 au soir : 2029 clos à solde nul ; 2030 ouvert, aucun trimestre ouvert, compte de réserve vide (solde 0).

État de la base de dev après cette recette : exercices 2026, 2027 et 2028 clos ; exercice 2029 ouvert, aucun trimestre ouvert, solde reporté de −1 760 000 (débit). Comptes jetables `recette1`, `recette2` remis dans leur état d'origine et `recette3` (créé le 17/11, OD + OP), tous désactivés. Direction DCM, poste INF, rôles ATGE et TGE, prestataire ORCA : désactivés puis réactivés pendant la recette.

## Retours des métiers, lots 1 à 3 (chantier du 20/11)

Prérequis : base recréée depuis `init.sql` (rôles FONDE et DIRECTEUR, permission `ligne:historique`). Comptes : un agent de direction (REF) et un directeur (DIRECTEUR) dans la même direction, un agent d'une autre direction, AFM, CDFM, OD, TGE, FONDE.

### Lot 1 : relevé, Fondé de pouvoir, export Excel

- [ ] Relevé du compte (TGE) : imprimer les trois onglets. Titres « RELEVÉ DE COMPTE DU FONDS D'ÉQUIPEMENT », « FONDS D'ÉQUIPEMENT — OPÉRATIONS EN ATTENTE DE VALIDATION », « … — OPÉRATIONS REJETÉES » ; une seule signature, celle du TGE, à droite.
- [ ] Compte FONDE : mêmes menus que le TGE ; « Mon compte » affiche « Fondé de pouvoir » ; valider une opération du compte en attente.
- [ ] Saisie des lignes : bouton « Excel » dans chaque onglet, avec un filtre (direction ou recherche). Le fichier s'ouvre dans Excel avec les accents, ne contient que les lignes affichées, et la colonne « Motif de rejet » n'existe que dans l'onglet des rejetées.

### Lot 2 : soumission par le directeur

- [ ] Agent de direction : créer un brouillon. Ni case à cocher ni bouton « Soumettre » ; bandeau « Vos brouillons sont soumis à l'approbation de votre directeur » ; la cloche ne signale pas de brouillon à soumettre.
- [ ] Directeur de la même direction : la cloche signale le brouillon ; le cocher et le soumettre (confirmation « Soumettre 1 brouillon(s) de la direction pour étude ? ») : la ligne passe « Soumis pour étude ».
- [x] Agent de direction, par l'API : `PATCH /api/lignes-budgetaires/bulk-statut?statut=D1` sur un de ses brouillons répond 403.
- [ ] CDFM : transmettre une ligne à l'OD ; la confirmation parle de transmission à l'OD, pas d'étude.
- [ ] TGE avec le rôle supplémentaire Directeur de direction : l'agent de la TGE crée un brouillon ; `tge` passe au profil « Directeur de direction », voit *Élaboration budgétaire* (lignes de la seule direction TGE) et soumet le brouillon pour étude. Sous le profil TGE, ni menu *Élaboration budgétaire* ni soumission.
- [ ] Administrateur : attribuer Directeur de direction en rôle supplémentaire à l'OD est refusé (rôle supplémentaire déjà pris, ou cumul `budget:create` / `budget:validate`).

### Lot 3 : historique d'une ligne

- [ ] Suivre une ligne : création (agent), modification du montant (agent), soumission (directeur), modification en D1 (AFM), transmission (CDFM), rejet avec motif (OD). L'historique (bouton « Historique » du tableau) liste ces six actions, la plus récente en tête, avec auteur et profil ; la modification montre « ancien → nouveau » ; le rejet affiche son motif.
  - *Recette du 20/11 (API, base locale) : serveur : six actions dans l'ordre (création, modification 1 000 000 → 550 000, soumission, modification AFM 600 000, transmission, rejet avec motif), auteurs et profils exacts. Soumission faite par le CDFM (même direction) faute de compte directeur ; écran non vérifié.*
- [ ] Même historique depuis la fiche de détail (bouton « Historique » en bas de la fiche).
- [x] Cloisonnement : l'agent d'une autre direction appelle `GET /api/lignes-budgetaires/{id}/historique` sur cette ligne : 403. AFM sur le brouillon d'une autre direction : 404.
- [x] Supprimer un brouillon qui a un historique : la suppression réussit.

### Lot 4 : correction d'une ligne rejetée

Prérequis : `budget:corriger-rejet` (AFM, CDFM) présente après recréation de la base.

- [ ] AFM, onglet « Instances rejetées » : clic sur une ligne rejetée (ou bouton « Corriger ») → fenêtre pré-remplie avec le rappel du motif. Changer le montant et enregistrer : message « Ligne corrigée, à soumettre de nouveau » ; une nouvelle ligne « Soumis pour étude » apparaît dans l'onglet « en attente ».
  - *Recette du 20/11 (API, base locale) : serveur : correction par l'AFM → 201, nouvelle ligne D1 liée à l'origine ; fenêtre et message non vérifiés à l'écran.*
- [ ] La ligne rejetée garde son statut et son motif, affiche « Corrigée » (clic : fiche de la correction) et n'a plus de bouton « Corriger ».
  - *Recette du 20/11 (API, base locale) : serveur : la ligne reste D3B avec son motif, la liste porte la correction ; mention « Corrigée » non vérifiée à l'écran.*
- [ ] Historique de la nouvelle ligne : les actions de la ligne rejetée, puis « Corrigée » et « Correction d'une ligne rejetée » avec l'écart de montant (ancien → nouveau).
  - *Recette du 20/11 (API, base locale) : serveur : chaîne complète (ligne rejetée puis correction) ; affichage des écarts non vérifié à l'écran.*
- [x] Corriger deux fois la même ligne, par l'API (`POST /api/lignes-budgetaires/{id}/correction`) : refus « déjà corrigée ». Sur une ligne non rejetée : refus « Seule une ligne rejetée peut être corrigée ».
  - *Recette du 20/11 (API, base locale) : refus « déjà corrigée » ; sur la correction elle-même (D1) : « Seule une ligne rejetée peut être corrigée ».*
- [ ] Agent de direction et OD : ni bouton « Corriger » ni clic de correction ; par l'API : 403.
  - *Recette du 20/11 (API, base locale) : API : 403 pour l'agent DAM et pour l'OD ; boutons non vérifiés à l'écran.*
- [x] Supprimer une ligne de correction (bouton ou `DELETE /api/lignes-budgetaires/{id}`) : refus « Une ligne de correction ne peut pas être supprimée ».
  - *Recette du 20/11 (API, base locale) : API : 400 avec le message attendu ; bouton non vérifié à l'écran.*
- [x] Changer la direction d'une correction par l'API (`PUT /api/lignes-budgetaires/{id}`) : refus « ne peut changer ni de direction ni d'exercice ».
- [x] La correction suit le circuit normal : transmission par le CDFM, visa de l'OD.
  - *Recette du 20/11 (API, base locale) : transmission CDFM (D2) puis visa OD (D3A) : 200.*
- [ ] Reprogrammation : corriger une ligne rejetée en remplaçant son trimestre (ex. T1 → T3) ; la nouvelle ligne porte T3, l'historique montre « T1 → T3 ». Un trimestre clôturé est grisé.
  - *Recette du 20/11 (API, base locale) : serveur : correction en T3 au lieu de T1, historique T1 puis T3 ; cases à cocher non vérifiées à l'écran.*
- [x] Agent de la direction : depuis sa ligne rejetée, l'historique montre aussi la correction (actions et écarts).
  - *Recette du 20/11 (API, base locale) : API : l'historique de la ligne rejetée, lu par l'agent DAM, finit par « Corrigée » puis « Correction d'une ligne rejetée » (450 000, T3) ; affichage des écarts non vérifié à l'écran.*
