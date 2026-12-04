# Guide Utilisateur — SYGEFE

**SYGEFE** (Système de Gestion du Fonds d'Équipement) est l'application de la **DGTCP** (Direction Générale du Trésor et de la Comptabilité Publique) du Togo qui couvre le cycle budgétaire du Fonds d'Équipement : élaboration du budget, exécution, aménagements, compte Fonds d'Équipement et rapports.

Adresse : **https://appli.tresorpublic.gouv.tg/sygefe/**

Ce guide s'adresse aux agents des directions et aux responsables du circuit budgétaire. L'**Administrateur** et l'**Auditeur** disposent en plus d'un guide d'exploitation qui décrit leurs écrans.

> Les encadrés **« Capture à insérer »** indiquent l'emplacement et le contenu des captures d'écran
> à ajouter. Les fichiers vont dans `docs/images/user_guide/` sous le nom indiqué ; remplacer
> ensuite l'encadré par `![Légende](images/user_guide/<nom>.png)`.

---

## Sommaire

1. [Introduction](#1-introduction)
2. [Connexion et sécurité du compte](#2-connexion-et-sécurité-du-compte)
3. [Tableau de bord](#3-tableau-de-bord)
4. [Élaboration budgétaire](#4-élaboration-budgétaire)
5. [Exécution budgétaire](#5-exécution-budgétaire)
6. [Compte Fonds d'Équipement](#6-compte-fonds-déquipement)
7. [Reporting et rapports](#7-reporting-et-rapports)
8. [Paramétrage système](#8-paramétrage-système)
9. [Annexes](#9-annexes)

---

## 1. Introduction

### 1.1 Rôles

Chaque utilisateur a un **rôle** qui détermine les menus et les actions auxquels il a accès.

| Sigle | Rôle | Responsabilité principale |
|-------|------|---------------------------|
| REF | Référent budgétaire | Collecte, rédige et saisit les prévisions budgétaires de **toute sa** direction (brouillons), que le directeur soumet |
| — | Directeur de direction | Saisie des besoins de sa direction et **soumission des brouillons pour étude** |
| AFM | Agent Finances et Matériel | Études et renseignement des prix des lignes budgétaires |
| CDFM | Chef Division Finances et Matériel | Saisie et soumission du budget au visa, saisie des liquidations, demandes d'aménagement, ouverture et fermeture des saisies des directions, **visa des clôtures** (trimestres et exercice) |
| OD | Ordonnateur Délégué | Visa du budget, validation des liquidations et des aménagements, exercices, ouverture des trimestres, **clôture** des trimestres et de l'exercice (après les visas) |
| OP | Ordonnateur Principal | Adoption du budget, approbation des liquidations |
| TGE | Trésorier Général de l'État | Validation des opérations du compte Fonds d'Équipement, autorisation des dépassements de solde, **visa de la clôture de l'exercice** |
| — | Fondé de pouvoir | Mêmes droits que le TGE |
| CDCF | Chef Division Consignation des Fonds | Saisie et soumission des opérations du compte Fonds d'Équipement |
| ACF | Agent Consignation des Fonds | Consultation et saisie sur le compte Fonds d'Équipement |
| — | Administrateur | Comptes utilisateurs et habilitations (aucun accès aux dossiers budgétaires) |
| — | Auditeur | Consultation du journal d'audit |

### 1.2 Délégation de rôle (double profil)

Un utilisateur peut recevoir **un seul rôle supplémentaire** en plus de son rôle principal. Le cas courant est un **OD qui reçoit aussi le rôle OP** : lorsque l'Ordonnateur Principal n'est pas disponible, l'Ordonnateur Délégué reçoit cette délégation. La délégation est accordée par l'Administrateur.

**Un seul profil est actif à la fois.** Le compte se connecte sur son rôle principal. Pour changer de profil, ouvrez le menu du compte dans l'en-tête et choisissez « Passer au profil … » : les menus et les actions sont alors ceux du profil choisi. Exemple : l'OD vise les dossiers sous son profil OD, passe au profil OP, puis adopte ou approuve.

**Directeur qui a déjà un rôle métier : cas du TGE.** Le Trésorier Général de l'État dirige aussi la direction TGE. Il reçoit le rôle **Directeur de direction** en rôle supplémentaire : les prévisions de la TGE sont saisies par un agent de direction, puis le TGE passe au profil « Directeur de direction » pour voir le menu *Élaboration budgétaire* (lignes de la seule direction TGE) et les soumettre au bureau du DAM. Sous son profil TGE, la cloche « À traiter » ne signale pas ces brouillons : il faut passer au profil directeur. L'Ordonnateur Délégué, directeur de la DAM, n'a pas ce rôle : les lignes de la DAM sont saisies par l'AFM et le CDFM, et il les vise en tant qu'OD.

**Personne ne valide son propre dossier.** Un compte ne peut ni viser, ni adopter, ni valider, ni approuver un dossier qu'il a lui-même créé (ligne budgétaire, liquidation, aménagement, opération du compte), quel que soit le profil actif. Il peut en revanche le soumettre ou le rejeter. La tentative est refusée avec un message.

### 1.3 Prise en main de l'interface

Après connexion, l'écran se compose de trois zones :

- **Menu (à gauche)** — il ne présente que les écrans auxquels votre rôle donne accès ;
- **En-tête (en haut)** — chemin de l'écran affiché, cloche **À traiter** (ce qui attend une action de votre part sur l'exercice ouvert, avec un lien vers l'écran concerné) et menu du compte (Mon compte, changer le mot de passe, déconnexion) ;
- **Zone de travail** — l'écran affiché.

Les tableaux suivent les mêmes règles partout : boutons d'action en bout de ligne (Détail, Modifier, Supprimer), cases à cocher pour traiter plusieurs dossiers à la fois, ligne cochée surlignée en bleu, changement de page en bas du tableau. Les messages s'affichent en haut de l'écran ; les erreurs de saisie restent affichées dans la fenêtre concernée. Un bandeau **vert** annonce une action terminée, un bandeau **orange** une action enregistrée qui attend encore une suite (par exemple une liquidation en dépassement, en attente du TGE), un bandeau **rouge** un refus.

Les **champs de montant** séparent les milliers pendant la frappe (« 1 500 000 ») et n'acceptent que des francs entiers, sans décimales.

> **Capture à insérer** — `01-01-interface.png`
> Écran d'accueil d'un compte métier (ex. CDFM) : menu de gauche déplié, en-tête, tableau de bord.
>
> &nbsp;
>
> &nbsp;

---

## 2. Connexion et sécurité du compte

### 2.1 Connexion

L'écran de connexion présente à gauche le logo de la DGTCP et sa tutelle (Ministère des Finances et du Budget, Direction Générale du Trésor et de la Comptabilité Publique), et à droite le formulaire de connexion.

L'accès se fait avec l'identifiant et le mot de passe fournis par l'Administrateur. L'icône en forme d'œil, au bout du champ du mot de passe, affiche ou masque ce qui a été tapé. Après plusieurs mots de passe incorrects de suite, le compte est **bloqué pendant quelques minutes** : attendez, ou demandez à l'Administrateur de le débloquer. En cas d'oubli du mot de passe, adressez-vous à l'Administrateur.

> **Capture à insérer** — `02-01-login.png`
> Écran de connexion : à gauche, photo de l'immeuble DGTCP, logo et tutelle en haut, nom de l'application au centre, mention de copyright en bas ; à droite, formulaire identifiant / mot de passe.
>
> &nbsp;
>
> &nbsp;

### 2.2 Menu du compte

Un clic sur votre nom, en haut à droite, donne accès à **Mon compte**, **Changer le mot de passe** et **Déconnexion**. La déconnexion ferme votre session sur tous les postes où vous étiez connecté. Si un message indique que la session n'a peut-être pas été fermée, fermez le navigateur, surtout sur un poste partagé.

> **Capture à insérer** — `02-02-menu-compte.png`
> Menu déroulant du compte ouvert dans l'en-tête.
>
> &nbsp;
>
> &nbsp;

### 2.3 Mon compte

Page en **lecture seule** : nom, matricule, email, téléphone, poste, direction, rôle. Toute modification est à demander à l'Administrateur.

> **Capture à insérer** — `02-03-mon-compte.png`
> Page Mon compte d'un utilisateur métier.
>
> &nbsp;
>
> &nbsp;

### 2.4 Changer le mot de passe

Accessible à tout moment depuis le menu du compte. Le mot de passe doit compter **entre 8 et 25 caractères**, avec au moins une majuscule, une minuscule, un chiffre et un caractère spécial. Les critères et une barre de force s'affichent pendant la saisie. Après le changement, vos sessions ouvertes sur d'autres postes sont fermées.

Si le mot de passe actuel est mal saisi plusieurs fois de suite, le changement est refusé pendant quelques minutes : attendez, ou demandez à l'Administrateur de débloquer le compte.

> **Capture à insérer** — `02-04-changer-mot-de-passe.png`
> Fenêtre de changement de mot de passe, critères partiellement remplis (barre de force visible).
>
> &nbsp;
>
> &nbsp;

### 2.5 Code de connexion par email (double authentification)

Lorsque l'Administrateur l'a activée, un **code à 6 chiffres** vous est envoyé par email après la saisie du mot de passe. Le code n'est valable que quelques minutes ; s'il n'arrive pas, vous pouvez en demander un nouveau, un nombre limité de fois. Après plusieurs codes erronés, le compte est bloqué pendant quelques minutes : attendez, puis recommencez la connexion, ou demandez à l'Administrateur de le débloquer.

> **Capture à insérer** — `02-05-code-2fa.png`
> Écran de saisie du code reçu par email.
>
> &nbsp;
>
> &nbsp;

### 2.6 Première connexion ou mot de passe réinitialisé

À la création de votre compte, ou après une réinitialisation par l'Administrateur, vous recevez **par email** un mot de passe provisoire. Il est **valable 24 heures** : passé ce délai, la connexion est refusée et il faut demander une nouvelle réinitialisation à l'Administrateur. À la première connexion, un écran vous demande de choisir votre propre mot de passe ; aucun autre écran n'est accessible tant que ce n'est pas fait. Le nouveau mot de passe suit les règles du [2.4](#24-changer-le-mot-de-passe) et doit être différent du mot de passe provisoire.

> **Capture à insérer** — `02-06-definir-mot-de-passe.png`
> Écran « Définir votre mot de passe », critères affichés en cours de saisie.
>
> &nbsp;
>
> &nbsp;

---

## 3. Tableau de bord

Le contenu du tableau de bord dépend de votre profil. Un sélecteur d'exercice, en haut à droite, choisit l'exercice affiché.

**Profils du budget (CDFM, OD, OP, AFM…)** — budget adopté de l'exercice : prévisionnel, exécuté, **crédits budgétaires disponibles** (prévisionnel moins exécuté, à ne pas confondre avec le solde du compte), taux d'exécution, **dotation et exécution par trimestre**, lignes les plus consommées, dernières liquidations et, selon les droits, solde et dernières opérations du compte Fonds d'Équipement. Un **référent budgétaire** ne voit que les chiffres de sa direction.

> **Capture à insérer** — `03-03-dashboard-metier.png`
> Tableau de bord d'un profil du budget (ex. OD) : indicateurs, graphique par trimestre, lignes les plus consommées.
>
> &nbsp;
>
> &nbsp;

> **Capture à insérer** — `03-04-dashboard-direction.png`
> Tableau de bord d'un référent budgétaire (chiffres limités à sa direction).
>
> &nbsp;
>
> &nbsp;

**Compte Fonds d'Équipement (TGE, Fondé de pouvoir, CDCF, ACF)** — solde du compte, dernières opérations.

> **Capture à insérer** — `03-05-dashboard-compte.png`
> Tableau de bord du compte Fonds d'Équipement (ex. CDCF).
>
> &nbsp;
>
> &nbsp;

---

## 4. Élaboration budgétaire

### 4.1 Circuit de validation

```
D0  Brouillon          ← un agent de direction saisit un besoin (visible de sa seule direction)
     ↓ le directeur de la direction soumet le brouillon pour étude
D1  Soumis pour étude  ← l'AFM et le CDFM créent directement leurs lignes en D1 ; l'AFM renseigne les prix
     ↓ le CDFM soumet au visa de l'OD
D2  Soumis à l'Ordonnateur Délégué
     ↓ l'OD valide                        ↓ l'OD rejette (motif obligatoire)
D3A Validé par l'Ordonnateur Délégué      D3B Rejeté par l'Ordonnateur Délégué
     ↓ l'OP adopte                        ↓ l'OP rejette (motif obligatoire)
D4A Adopté — base des liquidations        D4B Rejeté par l'Ordonnateur Principal
```

- Seules les lignes **adoptées (D4A)** peuvent recevoir des liquidations.
- Une ligne n'est modifiable qu'en brouillon (D0) ou saisie (D1). Une fois saisie, elle ne peut plus être modifiée, supprimée ni soumise à l'OD par un agent de direction : seul le CDFM le fait. Une ligne à montant nul peut être saisie (les prix sont renseignés ensuite), mais pas soumise à l'OD.
- Tant qu'une ligne est modifiable, son **imputation** (article, paragraphe, ligne) peut être corrigée depuis la fenêtre de modification, par exemple des fournitures de bureau saisies par erreur en matériel de bureau. Corriger l'imputation avant la soumission garantit des rapports fidèles.
- Une ligne se supprime en brouillon (par un compte de sa direction) ou une fois saisie (par le CDFM). Elle doit être rattachée à au moins un trimestre.
- Le montant d'une ligne est **quantité × prix unitaire**, arrondi au franc. Une quantité ou un prix trop élevé est refusé avec un message.
- Une action groupée porte sur 100 lignes au plus. Le motif d'un rejet est limité à 500 caractères.
- Un rejet reste visible : la ligne passe en statut rejeté et son motif se lit dans le détail.
- Seul le **directeur** soumet les brouillons de sa direction pour étude (D0 → D1) : l'agent de direction saisit, le directeur relit et soumet. Un bandeau le rappelle à l'agent sur l'écran de saisie.
- Une ligne rejetée se **corrige** : l'AFM ou le CDFM crée, à partir d'elle, une nouvelle ligne à soumettre de nouveau (voir [4.2](#42-saisie-des-lignes)). La ligne rejetée reste visible avec son motif.
- Les **brouillons** ne sont visibles que des comptes de la direction concernée (pour la DAM : l'AFM et le CDFM). Les totaux d'un référent budgétaire n'incluent pas les brouillons des autres directions.

### 4.2 Saisie des lignes

Écran : *Élaboration budgétaire → Saisie des lignes*, avec trois onglets : **Instances en attente**, **Instances validées**, **Instances rejetées**. Filtres par exercice, direction et trimestre ; recherche par code ou libellé ; impression de la liste et **export Excel** (bouton **Excel**, à côté de **Imprimer**) : le fichier reprend les lignes de l'onglet affiché, filtres appliqués, avec l'imputation, l'activité, la direction, les trimestres, la quantité, le prix unitaire, le montant, le statut et, pour les rejetées, le motif.

**État pour le comité de direction (AFM, CDFM).** Le bouton **État pour le comité** imprime toutes les lignes au statut « Soumis pour étude » de toutes les directions, pour l'exercice choisi, sans tenir compte des filtres ni de la recherche. Le document, au format A4 paysage avec l'en-tête officiel, est classé par article, paragraphe et ligne budgétaire. Pour chaque ligne budgétaire (par exemple FORMATION), il donne le total toutes directions, puis, pour chaque direction, son total et ses activités (trimestre, quantité, prix unitaire, montant). Une colonne vide **Décision / observations** permet de noter les arbitrages pendant la séance. Le total général figure à la fin.

> **Capture à insérer** — `04-01-elaboration-liste.png`
> Liste des lignes budgétaires (vue CDFM, onglet « Instances en attente »), avec quelques lignes cochées.
>
> &nbsp;
>
> &nbsp;

Le bouton **+ Nouvelle saisie** ouvre la **saisie en lot** : on choisit l'imputation (Article → Paragraphe → Ligne), puis, pour chaque trimestre concerné, la quantité et le prix unitaire ; la ligne est ajoutée au **panier de prévisions**. Le panier peut contenir plusieurs lignes, enregistrées ensemble.

> **Capture à insérer** — `04-02-saisie-lot.png`
> Saisie en lot : formulaire à gauche, panier de prévisions à droite avec deux ou trois lignes.
>
> &nbsp;
>
> &nbsp;

Le bouton de détail d'une ligne affiche son imputation, ses montants (initial, aménagements, actuel), ses trimestres, sa justification et, le cas échéant, le motif de rejet.

**Soumission par le directeur.** Le directeur coche les brouillons de sa direction (onglet « Instances en attente ») puis clique sur **Soumettre** ; une fenêtre de confirmation récapitule le nombre de lignes et le montant. La cloche **À traiter** lui signale les brouillons en attente de soumission.

**Historique d'une ligne.** Le bouton **Historique** (icône d'horloge, en bout de ligne ou en bas de la fenêtre de détail) affiche le journal de la ligne, la plus récente action en tête : date, auteur et profil, action (création, modification, soumission, transmission à l'OD, visa, adoption, rejet, correction), statut atteint. La première action montre toutes les valeurs de la ligne ; les suivantes ne montrent que ce qui a changé, l'ancienne valeur barrée suivie de la nouvelle (ex. « 1 000 000 → 550 000 »). Le motif d'un rejet s'affiche en rouge.

**Corriger une ligne rejetée (AFM, CDFM).** Dans l'onglet « Instances rejetées », un clic sur la ligne (ou le bouton **Corriger**) ouvre la fenêtre de modification, pré-remplie, avec le rappel du motif du rejet ; on y corrige l'imputation, la quantité, le prix et, pour reprogrammer l'activité, les **trimestres** (un trimestre clôturé ne peut pas être choisi). À l'enregistrement, une **nouvelle ligne** est créée au statut « Soumis pour étude », dans la même direction, et suit le circuit normal ; le message « Ligne corrigée, à soumettre de nouveau » s'affiche. La ligne rejetée quitte alors l'onglet « Instances rejetées » et ne peut plus être corrigée. La nouvelle ligne porte, à côté de son statut, la mention **Corrigée** (un clic ouvre l'historique). L'historique réunit les deux lignes : actions de la ligne rejetée, avec son motif, puis de la correction, avec les écarts (prix, trimestres…). Dans l'historique, chaque point a la couleur du statut de l'étape. La direction suit ainsi la correction apportée par le bureau du DAM.

> **Capture à insérer** — `04-03-detail-ligne.png`
> Fenêtre de détail d'une ligne budgétaire.
>
> &nbsp;
>
> &nbsp;

Le CDFM peut **ouvrir ou fermer la saisie** des directions pour l'exercice. Saisie fermée, les directions ne peuvent plus créer de lignes, ni les modifier, ni valider leurs brouillons, et un bandeau leur indique « Les saisies sont actuellement fermées. Contactez l'administrateur du budget. ». Seuls l'Agent Finances et Matériel et le CDFM peuvent encore saisir. Les trimestres rattachés à une ligne doivent appartenir à l'année de l'exercice et ne pas être clôturés.

### 4.3 Exercices budgétaires (OD)

Écran : *Élaboration budgétaire → Exercices budgétaires*. Un seul exercice peut être **ouvert** à la fois : le bouton **Nouvel exercice** n'est disponible que si aucun exercice n'est ouvert. Les trimestres T1 à T4 sont créés avec l'exercice. L'année d'un nouvel exercice doit être **postérieure** à celle du dernier exercice.

La **clôture** d'un exercice se fait dans l'écran *Clôtures* (voir [5.3](#53-clôtures-od-cdfm-tge)), après le visa du CDFM et celui du TGE, lorsque **plus aucun dossier n'est en cours** et qu'aucun trimestre n'est ouvert ; ses trimestres jamais ouverts sont alors clôturés d'office. La clôture est **définitive** : un exercice clos ne se rouvre pas, et plus rien ne peut y être saisi, modifié, soumis, validé ou approuvé.

Le **solde du compte Fonds d'Équipement** est annuel : à la création d'un exercice, le solde du dernier exercice clos est **reporté sur le nouvel exercice** (voir [6.0](#60-solde-annuel-et-report)).

Les trimestres s'ouvrent **dans l'ordre** (T1, puis T2…), un seul à la fois : un trimestre ne s'ouvre pas tant que les précédents ne sont pas clôturés.

> **Capture à insérer** — `04-04-exercices.png`
> Liste des exercices budgétaires (un exercice ouvert).
>
> &nbsp;
>
> &nbsp;

### 4.4 Visa et adoption

Les lignes à traiter apparaissent dans l'onglet « Instances en attente » de chaque ordonnateur : lignes **soumises (D2)** pour l'OD, lignes **validées (D3A)** pour l'OP. On coche les lignes, puis **Valider** ou **Adopter** ; le **rejet** se fait ligne par ligne, avec un motif obligatoire. Une fenêtre de confirmation récapitule le nombre de lignes et le montant avant toute action.

Un OD qui a aussi le rôle OP vise d'abord sous son profil OD, puis passe au profil OP (menu du compte, dans l'en-tête) pour adopter. Une ligne ne passe jamais directement de « soumise » à « adoptée ».

Rappel : une ligne ne peut être ni validée ni adoptée par le compte qui l'a créée (voir [1.2](#12-délégation-de-rôle-double-profil)).

> **Capture à insérer** — `04-05-validation-od.png`
> Vue de l'OD : lignes soumises cochées et barre d'actions (Rejeter / Valider).
>
> &nbsp;
>
> &nbsp;

> **Capture à insérer** — `04-06-confirmation.png`
> Fenêtre de confirmation d'une validation (ou d'une adoption).
>
> &nbsp;
>
> &nbsp;

---

## 5. Exécution budgétaire

### 5.1 Liquidations

Une liquidation se saisit sur une ligne **adoptée (D4A)**.

```
C1  Créée                  ← le CDFM saisit la liquidation
     ↓ le CDFM soumet
C2  Soumise à l'OD
     ↓ l'OD valide                    ↓ l'OD rejette (motif obligatoire)
C3A Validée par l'OD                 C3B Rejetée par l'OD
     ↓ l'OP approuve                  ↓ l'OP rejette (motif obligatoire)
C4A Approuvée — imputée sur la ligne et débitée du compte Fonds d'Équipement
                                      C4B Rejetée par l'OP
Si le débit dépasse le solde du compte :
C4T En attente d'autorisation du TGE  → C4A (autorisée, le solde devient négatif)
                                      → C4R (refusée, motif obligatoire)
```

L'imputation sur la ligne budgétaire et le débit du compte n'ont lieu qu'à l'approbation finale (C4A).

Écran : *Exécution budgétaire → Liquidations*, avec trois onglets (en attente, validées, rejetées), des filtres par exercice, direction et trimestre, et un champ de **recherche** (référence, objet, prestataire, nature de la dépense ou code de la ligne) qui s'applique à l'onglet affiché. La liste affiche pour chaque liquidation : date, ligne budgétaire, direction, trimestre, **prestataire ou nature de la dépense** (précédé de l'étiquette « Externe » ou « Interne »), référence, montant et statut. Les pièces justificatives (bon de commande, bon de livraison, facture, autre pièce) sont visibles dans le **détail**.

> **Capture à insérer** — `05-01-liquidations-liste.png`
> Liste des liquidations (vue CDFM, onglet « en attente »).
>
> &nbsp;
>
> &nbsp;

**Nouvelle liquidation** — seules les lignes adoptées dont le trimestre est **ouvert** sont proposées. Le formulaire affiche le prévisionnel, l'exécuté et le **disponible** de la ligne (en vert s'il reste des crédits, en rouge sinon). Deux types :

- **Prestation externe** : choix du **prestataire** (voir [8.2](#82-prestataires)). Seuls les prestataires **actifs** sont proposés. Les liquidations déjà saisies avec un prestataire désactivé depuis ne sont pas affectées : elles restent modifiables tant qu'elles sont en brouillon et poursuivent leur circuit jusqu'au bout. L'**objet** est obligatoire : ce que paie la liquidation, en une phrase de 150 caractères au plus (ex. « Acquisition de 2 véhicules administratifs ») ; il est repris sur le relevé du compte. Les détails (caractéristiques du matériel, etc.) vont dans l'**observation** ;
- **Dépense interne** : saisie de la **nature de la dépense**.

Viennent ensuite le montant, la date, les pièces justificatives et une observation. La **date est obligatoire** ; l'observation est facultative (2 000 caractères au plus). Le **trimestre** n'est pas à choisir : un seul trimestre étant ouvert à la fois, le formulaire reprend d'office le trimestre en cours (« T2 – Ouvert »). Si aucun trimestre n'est ouvert, la saisie est impossible.

**Pièces justificatives (facultatives)** — aucune pièce n'est exigée. Pour en renseigner une, choisissez son type dans la liste **Ajouter une pièce** (bon de commande, bon de livraison, facture ou autre pièce) : un bloc apparaît, avec le **numéro** de la pièce et la possibilité de **joindre son fichier** (le scan ou la photo). Une pièce ajoutée doit avoir son **numéro** : tant qu'il est vide, le bouton d'enregistrement reste grisé (renseignez-le, ou retirez la pièce avec ✕). Le fichier, lui, reste facultatif. Une pièce a **un seul fichier** : en joindre un autre le remplace. Formats acceptés : **PDF, JPEG et PNG**, **5 Mo** au plus. Le bouton ✕ d'un bloc retire la pièce (son numéro et son fichier).

- Les fichiers choisis, remplacés ou retirés sont pris en compte au clic sur **Enregistrer**, avec le reste du formulaire ; **Annuler** n'enregistre rien. Si un fichier est refusé à ce moment, la liquidation est tout de même enregistrée et un message l'indique : reprenez le fichier depuis la modification du brouillon.
- Les pièces se modifient tant que la liquidation est **en brouillon**. Une fois la liquidation soumise, elles sont figées ; toute personne qui voit la liquidation peut **télécharger** les fichiers depuis le détail.

Tant qu'une liquidation est en cours (brouillon, soumise, validée ou en attente du TGE), son trimestre et son exercice **ne peuvent pas être clôturés** (voir [5.3](#53-clôtures-od-cdfm-tge)) : elle doit d'abord être menée à son terme ou rejetée.

> **Capture à insérer** — `05-02-liquidation-saisie.png`
> Formulaire de saisie d'une liquidation, ligne choisie (disponible affiché), type « Prestation externe ».
>
> &nbsp;
>
> &nbsp;

> **Capture à insérer** — `05-03-liquidation-detail.png`
> Détail d'une liquidation (référence, montants, prestataire ou nature, pièces justificatives).
>
> &nbsp;
>
> &nbsp;

**Validation et approbation** — elles fonctionnent comme pour le budget (voir [4.4](#44-visa-et-adoption)) : l'OD valide les liquidations soumises, l'OP approuve les liquidations validées. Un OD qui a aussi le rôle OP valide sous son profil OD, puis passe au profil OP pour approuver. Une liquidation ne peut être ni validée ni approuvée par le compte qui l'a créée.

**Dépassement du solde** — quand une approbation fait passer une ou plusieurs liquidations en attente d'autorisation du TGE (C4T), le bandeau est **orange** et non vert, et reste affiché jusqu'à ce que vous le fermiez : l'approbation est enregistrée, mais la dépense n'est pas encore imputée (voir [6.3](#63-dépassements-de-solde-tge)).

### 5.2 Aménagement budgétaire

Écran : *Exécution budgétaire → Aménagement budgétaire* (CDFM et OD). Trois onglets : **Virements de crédits** et **Réaffectation trimestrielle** pour le CDFM, **Validation OD** pour l'OD. Les lignes d'un **trimestre clôturé** n'y sont plus proposées, ni à débiter ni à créditer.

**Virements de crédits** — transfert de crédits entre deux lignes adoptées **différentes** (autre direction, autre compte ou autre activité). Entre deux trimestres d'une même ligne, il faut passer par la réaffectation. Le virement est soumis à la validation de l'OD.

> **Capture à insérer** — `05-04-amenagement-virement.png`
> Onglet Virements : formulaire de virement (ligne source, ligne cible, montant).
>
> &nbsp;
>
> &nbsp;

**Réaffectation trimestrielle** — déplacement de crédits entre les trimestres d'une **même ligne**, soumis à la validation de l'OD. Un trimestre **clôturé** ne peut plus être crédité.

> **Capture à insérer** — `05-05-amenagement-reaffectation.png`
> Onglet Réaffectations : formulaire de réaffectation entre deux trimestres.
>
> &nbsp;
>
> &nbsp;

**Validation (OD)** — liste des virements et réaffectations soumis ; l'approbation applique aussitôt l'aménagement sur les lignes. Un rejet exige un motif. Un aménagement ne peut pas être approuvé par le compte qui l'a créé (il peut le rejeter) : les aménagements sont donc saisis par le CDFM.

> **Capture à insérer** — `05-06-amenagement-validation.png`
> Onglet Validation OD avec une demande en attente.
>
> &nbsp;
>
> &nbsp;

**Trimestres** — un seul trimestre est **ouvert** à la fois, et seul un trimestre ouvert accepte des liquidations. L'ouverture et la clôture des trimestres se font dans l'écran *Clôtures* (voir [5.3](#53-clôtures-od-cdfm-tge)). À la **clôture** d'un trimestre, le reliquat non consommé de chaque ligne est **reporté** sur le trimestre suivant (il est déplacé, pas dupliqué ; une mention « [Report …] » est ajoutée à la justification).

> **Capture à insérer** — `05-07-clotures.png`
> Écran Clôtures (T1 clôturé, T2 ouvert et visé, exercice en attente de ses visas).
>
> &nbsp;
>
> &nbsp;

### 5.3 Clôtures (OD, CDFM, TGE)

Écran : *Clôtures*. Il réunit l'ouverture et la clôture des **trimestres** et la clôture de l'**exercice**. Une clôture est **définitive** ; elle demande le visa des responsables concernés et **plus aucun dossier en cours**.

| Clôture | Visa préalable | Prononcée par |
|---|---|---|
| Trimestre | Chef Division Finances et Matériel | Ordonnateur Délégué |
| Exercice | Chef Division Finances et Matériel **et** Trésorier Général de l'État | Ordonnateur Délégué |

**Dossiers en cours** — l'écran les compte pour chaque trimestre ouvert et pour l'exercice : lignes budgétaires soumises mais ni adoptées ni rejetées (les brouillons des directions ne comptent pas : une direction qui n'a pas soumis ses prévisions à temps ne bloque pas la clôture), liquidations non terminées, dépassements en attente du TGE, aménagements en attente, opérations du compte non validées (pour l'exercice seulement). Tant qu'il en reste, le visa et la clôture sont refusés : il faut les terminer ou les rejeter.

**Visa** — le bouton **Viser la clôture** est disponible quand rien n'est en cours dans votre domaine (CDFM : lignes, liquidations, aménagements ; TGE : opérations du compte et dépassements). Le visa est une attestation : il ne bloque pas la saisie. Vous pouvez le **retirer** tant que la clôture n'est pas prononcée ; seul celui qui a posé un visa peut le retirer.

**Clôture (OD)** — le bouton **Clôturer** est disponible quand les visas sont posés et que rien n'est en cours ; sinon, l'écran indique ce qui manque. Pour confirmer, il faut **retaper** le trimestre (« T1 ») ou l'année de l'exercice. La clôture d'un exercice demande aussi qu'aucun trimestre ne soit ouvert. Celui qui a posé un visa ne peut pas prononcer la clôture correspondante, même en changeant de profil. L'exercice suivant se crée ensuite dans *Exercices budgétaires*.

> **Capture à insérer** — `05-08-clotures-exercice.png`
> Écran Clôtures : les deux visas de l'exercice et le bouton de clôture.
>
> &nbsp;

---

## 6. Compte Fonds d'Équipement

*(TGE, Fondé de pouvoir, CDCF et ACF)*

```
FR1  Brouillon          ← le CDCF (ou l'ACF) saisit une opération (crédit ou débit)
      ↓ soumission au TGE
FR2  Soumise au TGE
      ↓ le TGE valide                    ↓ le TGE rejette (motif obligatoire)
FR3A Validée — solde mis à jour         FR3B Rejetée
```

### 6.0 Solde annuel et report

Le solde du compte est **annuel** : chaque exercice budgétaire a son propre compte. La **clôture d'un trimestre ne modifie pas le solde**.

À la création de l'exercice suivant, le solde du dernier exercice clos est **reporté sur le compte du nouvel exercice**. Le relevé du nouvel exercice affiche alors une ligne **« Report du solde de l'exercice AAAA »**, déjà validée, à la date du jour : en **crédit** si le solde est positif, en **débit** du montant correspondant s'il est négatif, et aucune ligne si le solde est nul. Cette ligne ne se modifie pas et ne se supprime pas. Le solde du nouvel exercice est ainsi égal à celui de l'exercice précédent. Le compte de l'ancien exercice reste consultable, avec son solde de clôture.

### 6.1 Relevé de compte

Trois onglets : **en attente**, **rejetées**, **relevé validé**. Le relevé présente les opérations validées avec le solde avant et après chacune ; filtres par période et par type d'opération ; impression du relevé.

Le document imprimé s'intitule **« Relevé de compte du Fonds d'Équipement »** (onglet du relevé validé), **« Fonds d'Équipement — opérations en attente de validation »** ou **« Fonds d'Équipement — opérations rejetées »**. Il porte une seule signature, celle du **Trésorier Général de l'État**.

> **Capture à insérer** — `06-01-releve.png`
> Relevé du compte (onglet « relevé validé »), solde affiché en haut.
>
> &nbsp;
>
> &nbsp;

### 6.2 Saisie et validation des opérations

Le CDCF saisit les opérations manuelles (crédit ou débit), les modifie tant qu'elles sont en brouillon, puis les **soumet au TGE**. Le TGE coche les opérations soumises et les **valide** (le solde est mis à jour), ou en **rejette** une avec un motif. Un débit supérieur au solde est refusé à la validation. La **date de l'opération est obligatoire**.

Une action groupée (soumission, validation) porte sur 100 opérations au plus ; la barre d'actions et la fenêtre de confirmation affichent séparément le **total des crédits** et le **total des débits** de la sélection, qui ne s'additionnent pas.

Tant qu'une opération est en brouillon ou soumise, l'exercice **ne peut pas être clôturé** (voir [5.3](#53-clôtures-od-cdfm-tge)). Une opération ne peut pas être validée par le compte qui l'a saisie.

> **Capture à insérer** — `06-02-operation-saisie.png`
> Formulaire de nouvelle opération (solde disponible affiché).
>
> &nbsp;
>
> &nbsp;

### 6.3 Dépassements de solde (TGE)

Chaque liquidation approuvée débite automatiquement le compte. Si ce débit dépasse le solde, la liquidation passe **en attente du TGE (C4T)** et apparaît dans le panneau des **dépassements** du TGE, qui l'**autorise** (le solde devient négatif) ou la **refuse** avec un motif (C4R).

Dans le relevé, le libellé d'un débit de liquidation reprend l'objet de la liquidation (ex. « Acquisition de 2 véhicules administratifs »), ou la nature d'une dépense interne ; la référence de la liquidation figure dans sa propre colonne et permet d'en retrouver le détail (prestataire, pièces…) dans l'écran des liquidations. Le bouton **Détail** n'apparaît que dans l'onglet des opérations rejetées, pour lire le motif complet. Un débit autorisé en dépassement porte l'étiquette **Dépassement autorisé TGE** (à l'impression : « Dépassement autorisé par le TGE » sous le libellé).

> **Capture à insérer** — `06-03-depassements.png`
> Panneau des dépassements en attente (vue TGE).
>
> &nbsp;
>
> &nbsp;

---

## 7. Reporting et rapports

*(CDFM, OD, OP)*

### 7.1 États budgétaires (impression officielle)

*Reporting et rapports → États budgétaires* : **État d'exécution des dépenses** au format A4, filtrable par exercice, direction, trimestre et niveau de nomenclature, avec les colonnes **Initial**, **Aménagements** et **Actuel**. Impression (PDF) et export Excel.

> **Capture à insérer** — `07-01-etats.png`
> État d'exécution des dépenses (en-tête officiel, quelques lignes).
>
> &nbsp;
>
> &nbsp;

### 7.2 Reporting budgétaire (vue interactive)

*Reporting et rapports → Reporting budgétaire* : tableau dépliable (Chapitre → Article → Paragraphe → Ligne) avec prévisionnel, exécuté, disponible et taux d'exécution. Le taux est coloré : rouge (moins de 30 %), orange (de 30 à 70 %), vert (plus de 70 %).

> **Capture à insérer** — `07-02-reporting.png`
> Reporting hiérarchique avec un article déplié.
>
> &nbsp;
>
> &nbsp;

---

## 8. Paramétrage système

*(AFM et CDFM)*

### 8.1 Nomenclature budgétaire

Arborescence Chapitre → Article → Paragraphe → Ligne, gérée par **versions** (brouillon → active → archivée, une seule version active à la fois). Une nouvelle version peut être créée en copiant une version existante.

Règles :

- la nomenclature est **réservée à l'AFM et au CDFM** : eux seuls voient les boutons de création, de modification et de gestion des versions. Les autres profils la consultent sans pouvoir la modifier ;
- un élément se rattache à un **parent** de la même version ; son **niveau** découle du parent (article : 1, paragraphe : 2, ligne : 3) ; le **code** compte 20 caractères au plus ;
- un élément déjà utilisé par des lignes budgétaires, ou qui a des **éléments rattachés**, ne peut pas être supprimé : supprimez d'abord les éléments rattachés ;
- une version **vide** ne peut pas être activée ;
- une ligne budgétaire s'impute sur une **ligne (niveau 3) de la version active**.

> **Capture à insérer** — `08-01-nomenclature.png`
> Écran de la nomenclature (version active, un article déplié).
>
> &nbsp;
>
> &nbsp;

### 8.2 Prestataires

Répertoire des entreprises et consultants individuels, utilisé pour les liquidations de type « Prestation externe ». Un prestataire **désactivé** n'est plus proposé pour les nouvelles liquidations ; les liquidations déjà en cours avec ce prestataire ne sont pas affectées.

Règles :

- un prestataire **jamais utilisé** se supprime ;
- un prestataire **utilisé dans une liquidation**, même en brouillon, ne peut pas être supprimé : désactivez-le. Le refus s'affiche avec un message ;
- dès qu'une liquidation qui l'utilise a été soumise, son **identité** (type, dénomination, nom, prénom, identifiant fiscal, numéro de pièce) n'est plus modifiable : les champs sont en lecture seule. L'**adresse**, le **téléphone**, l'**email** et l'**état actif** restent modifiables ;
- l'**identifiant fiscal** est unique : un doublon est refusé avec un message ;
- la liste proposée lors de la saisie d'une liquidation ne contient que les prestataires actifs, triés par nom.

> **Capture à insérer** — `08-02-prestataires.png`
> Liste des prestataires.
>
> &nbsp;
>
> &nbsp;

---

## 9. Annexes

### 9.1 Glossaire des statuts

| Code | Signification | Domaine |
|------|---------------|---------|
| D0 | Brouillon (direction) | Budget |
| D1 | Soumis pour étude | Budget |
| D2 | Soumis à l'Ordonnateur Délégué | Budget |
| D3A / D3B | Validé / Rejeté par l'Ordonnateur Délégué | Budget |
| D4A / D4B | Adopté / Rejeté par l'Ordonnateur Principal | Budget |
| C1 | Créée (brouillon) | Liquidation |
| C2 | Soumise à l'OD | Liquidation |
| C3A / C3B | Validée / Rejetée par l'OD | Liquidation |
| C4A / C4B | Approuvée / Rejetée par l'Ordonnateur Principal | Liquidation |
| C4T | Approuvée, en attente d'autorisation du TGE (dépassement de solde) | Liquidation |
| C4R | Dépassement refusé par le TGE | Liquidation |
| En attente | Aménagement en attente de validation | Aménagement |
| Approuvé / Rejeté | Aménagement traité | Aménagement |
| FR1 | Opération en brouillon | Compte Fonds d'Équipement |
| FR2 | Opération soumise au TGE | Compte Fonds d'Équipement |
| FR3A / FR3B | Opération validée / rejetée | Compte Fonds d'Équipement |

### 9.2 Questions fréquentes

**Je ne vois pas le bouton « Soumettre » sur mes brouillons.**
La soumission des brouillons revient au directeur de votre direction : saisissez vos lignes, il les soumet pour étude.

**Une ligne a été rejetée : comment la reprendre ?**
La correction revient au bureau du DAM (AFM ou CDFM), qui maîtrise les prix et la programmation : la direction n'a rien à refaire. Une nouvelle ligne est créée et reprend le circuit ; la ligne rejetée reste visible avec son motif, et son historique montre la correction (voir [4.2](#42-saisie-des-lignes)).

**Je ne vois pas un menu que je devrais avoir.**
Les menus dépendent des droits de votre rôle. Contactez l'Administrateur.

**J'ai oublié mon mot de passe.**
Demandez une réinitialisation à l'Administrateur : un mot de passe provisoire vous sera envoyé par email. Il n'existe pas de réinitialisation depuis l'écran de connexion.

**Mon mot de passe provisoire a expiré.**
Un mot de passe provisoire est valable 24 heures. Demandez une nouvelle réinitialisation à l'Administrateur : un nouveau mot de passe provisoire vous sera envoyé par email.

**Mon compte est bloqué.**
Après plusieurs mots de passe ou codes de connexion incorrects, le compte est bloqué pendant quelques minutes. Attendez, ou demandez à l'Administrateur de le débloquer.

**Je n'arrive plus à me connecter alors que mon mot de passe est correct.**
Votre rôle a peut-être été suspendu. Contactez l'Administrateur.

**Pourquoi ne puis-je pas saisir de liquidation sur une ligne ?**
La ligne doit être adoptée (D4A) et son trimestre **ouvert** par l'Ordonnateur Délégué (voir [5.3](#53-clôtures-od-cdfm-tge)). Si aucun trimestre n'est ouvert, aucune liquidation ne peut être saisie.

**Après une approbation, le bandeau est orange au lieu de vert.**
Au moins une liquidation dépasse le solde du compte Fonds d'Équipement : elle attend l'autorisation du Trésorier Général de l'État (voir [6.3](#63-dépassements-de-solde-tge)).

**Le bouton « Clôturer » est grisé.**
Une clôture demande le visa des responsables concernés et plus aucun dossier en cours. L'écran *Clôtures* liste ce qui manque : visa en attente, dossiers à terminer ou à rejeter, trimestre encore ouvert (voir [5.3](#53-clôtures-od-cdfm-tge)).

**Le bouton « Viser la clôture » est grisé.**
Il reste des dossiers en cours dans votre domaine ; l'écran en donne le nombre par nature. Terminez-les ou rejetez-les, puis visez.

**Le bouton « Nouvel exercice » est grisé.**
Un exercice est encore ouvert. Il faut d'abord le clôturer dans l'écran *Clôtures* ; le solde du compte sera reporté sur le nouvel exercice à sa création.

**Je ne trouve plus l'onglet « Ouverture des trimestres ».**
L'ouverture et la clôture des trimestres se font désormais dans l'écran *Clôtures*.

**Pourquoi ne puis-je pas adopter ou approuver alors que j'ai reçu la délégation OP ?**
Un seul profil est actif à la fois. Tant que votre profil actif est OD, vous visez et validez ; pour adopter ou approuver, passez au profil OP depuis le menu de votre compte, dans l'en-tête (« Passer au profil OP »). Voir [1.2](#12-délégation-de-rôle-double-profil).

**Un message « Vous ne pouvez ni valider ni approuver …, que vous avez vous-même créé(e) » s'affiche.**
Un dossier ne peut pas être validé par le compte qui l'a créé, quel que soit le profil actif (voir [1.2](#12-délégation-de-rôle-double-profil)). Une autre personne habilitée doit s'en charger.

**Un message « Ce dossier n'existe plus : il a été supprimé entre-temps » s'affiche.**
Une autre personne a supprimé ce brouillon pendant que vous agissiez dessus. Rechargez la liste : le dossier n'y figure plus.

**Un message « Erreur serveur inattendue (référence : …) » s'affiche.**
Notez la **référence** indiquée et transmettez-la au support : elle permet de retrouver rapidement la cause du problème.
