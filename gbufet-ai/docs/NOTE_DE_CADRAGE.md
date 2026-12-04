# Note de cadrage — Assistant IA de SYGEFE

**Projet** : mémoire de Master 2 IA & Big Data
**Application support** : SYGEFE (GBUFET), Gestion du Budget du Fonds d'Équipement du Trésor, DGTCP Togo
**Autorisation** : accord de la hiérarchie de la DGTCP obtenu
**Date** : 3 décembre 2026
**Soutenance visée** : septembre-octobre 2027

---

## 1. Contexte

SYGEFE couvre le cycle budgétaire du Fonds d'Équipement du Trésor : élaboration (D0 à D4), exécution par liquidations (C1 à C4), compte du Fonds d'Équipement et clôtures. L'application est livrée (version 1.0.0) et ses utilisateurs ont des profils variés : référents de direction, AFM, CDFM, ordonnateurs, Trésorier Général.

Trois difficultés se posent au quotidien :

- **L'appropriation de l'outil.** Les utilisateurs sont parfois peu à l'aise avec l'informatique. Le guide utilisateur existe, mais on le consulte peu.
- **La connaissance des règles.** Les opérations budgétaires obéissent à un corpus juridique dense : lois de finances, décrets, arrêtés et directives de l'UEMOA. Ces textes sont dispersés et difficiles d'accès.
- **L'accès à l'information chiffrée.** Les états prévus ne répondent pas à toutes les questions. Toute question nouvelle demande une extraction manuelle.

## 2. Problématique

> Comment un assistant conversationnel fondé sur un grand modèle de langage peut-il donner aux utilisateurs d'un système de gestion budgétaire public un accès fiable à la documentation, à la réglementation et aux données, sans produire d'information fausse et sans contourner les droits d'accès ?

Deux mots portent le sujet :

- **Fiable** : un modèle de langage invente facilement des chiffres et des articles de loi. Dans un contexte de finances publiques, une réponse fausse qui paraît juste est pire que pas de réponse.
- **Droits d'accès** : SYGEFE cloisonne les données par profil et par direction. L'assistant ne doit rien révéler qu'un utilisateur ne pourrait pas voir dans l'application.

## 3. Objectifs

### Objectif général

Intégrer à SYGEFE un assistant conversationnel en français, fondé sur la génération augmentée par recherche (RAG) et l'appel d'outils, puis évaluer sa fiabilité.

### Objectifs spécifiques (périmètre figé)

| # | Fonction | Exemple de question | Technique |
|---|---|---|---|
| F1 | Support utilisateur | « Comment corriger une ligne rejetée ? » | RAG sur la documentation de SYGEFE |
| F2 | Législation financière | « Quelles sont les règles d'un virement de crédit selon la directive UEMOA ? » | RAG sur le corpus juridique, avec citation obligatoire |
| F3 | Rapports prévus | « Donne-moi l'état d'exécution du 2e trimestre. » | Appel des états existants |
| F4 | Rapports non prévus | « Quelles directions ont liquidé plus de 80 % de leurs crédits de fournitures ? » | Combinaison d'outils de requête contrôlés |
| F5 | Projections | « Quel budget prévoir pour le matériel de bureau l'an prochain ? » | Calcul statistique par le code, explication par le modèle |

Les fonctions peuvent se combiner dans une même réponse. Par exemple : « Ai-je le droit de faire ce virement ? » mobilise F2 (la règle) et F4 (la situation de la ligne).

## 4. Principes directeurs

1. **Le modèle ne produit jamais un chiffre.** Tout montant vient d'un outil qui interroge les données. Le modèle choisit l'outil, lit le résultat et le met en forme.
2. **Toute affirmation juridique est sourcée.** Chaque réponse sur la réglementation cite le texte, l'article et la date. Sans source trouvée, l'assistant répond qu'il ne sait pas.
3. **Les droits de l'utilisateur s'appliquent.** L'assistant interroge SYGEFE avec l'identité de l'utilisateur connecté. Un REF ne voit que sa direction et l'Auditeur ne voit aucune donnée métier.
4. **Lecture seule.** L'assistant ne crée, ne modifie, ne soumet et ne valide rien.
5. **Souveraineté des données.** Le modèle de langage tourne en local. Aucune donnée budgétaire ne part vers un service extérieur.
6. **Transparence des projections.** Une projection affiche toujours sa méthode, ses hypothèses et la période de données utilisée.

## 5. Hors périmètre

- Toute action d'écriture dans SYGEFE (saisie, soumission, visa).
- Les fonctions non listées en section 3. Les idées nouvelles vont dans la section « Perspectives » du mémoire.
- Le conseil juridique engageant la DGTCP : l'assistant informe, il ne décide pas.
- La mise en production à la DGTCP : le module est conçu pour pouvoir l'être, mais l'objectif du mémoire est un prototype évalué.

## 6. Données

| Source | Usage | Remarque |
|---|---|---|
| Documentation de SYGEFE (USER_GUIDE, WORKFLOWS, guides de formation) | F1 | Déjà rédigée et à jour |
| Corpus juridique (lois, décrets, arrêtés, directives UEMOA) | F2 | À collecter et préparer : voir [CORPUS_JURIDIQUE.md](CORPUS_JURIDIQUE.md) |
| Données budgétaires de SYGEFE | F3, F4, F5 | **Données fictives uniquement** pour le développement, l'évaluation et la soutenance |

**Données fictives.** Aucune donnée réelle de la DGTCP n'apparaît dans le mémoire ni devant le jury. Un générateur produira un jeu réaliste : directions, nomenclature, plusieurs exercices, liquidations, rejets, avec des tendances et des saisonnalités plausibles. Il faut **au moins trois exercices** simulés pour que les projections (F5) aient un sens. Le mémoire le dira explicitement.

## 7. Livrables

1. Le module `gbufet-ai` (service Python) et son intégration dans SYGEFE (point d'entrée côté backend, panneau de discussion côté Angular).
2. Le corpus juridique préparé et indexé.
3. Le générateur de données fictives.
4. Le jeu de questions d'évaluation et les résultats mesurés.
5. Le mémoire et le support de soutenance.

## 8. Risques et parades

| Risque | Probabilité | Parade |
|---|---|---|
| Dérive du périmètre (« et plein d'autres choses ») | Élevée | Périmètre figé en section 3. Toute idée nouvelle va dans les perspectives |
| Hallucination de chiffres ou d'articles | Élevée sans parade | Principes 1 et 2. Mesure du taux d'hallucination dans l'évaluation |
| Corpus juridique de mauvaise qualité (PDF scannés, versions multiples) | Élevée | Reconnaissance de caractères, découpage par article, métadonnées de statut. Le travail est commencé tôt (phase 2) |
| Modèle local trop lent ou trop faible en français | Moyenne | Comparaison de 2 ou 3 modèles. Choix motivé par les mesures |
| Machine insuffisante pour faire tourner le modèle | Moyenne | Modèles quantifiés de 7 à 14 milliards de paramètres. Mesure des temps de réponse |
| Projections non crédibles | Moyenne | Méthodes simples et explicables, limites affichées, historique simulé sur plusieurs exercices |
| Fuite de données entre profils | Faible | Relais de l'identité de l'utilisateur vers SYGEFE. Tests dédiés dans l'évaluation |
| Manque de temps (travail à temps plein) | Moyenne | Démarrage en décembre 2026, objectif « prêt » en juin 2027, marge de trois mois |

## 9. Critères de réussite

- Chaque fonction F1 à F5 répond correctement à au moins **80 %** des questions de son jeu d'évaluation.
- **Aucun** chiffre inventé et **aucun** article cité qui n'existe pas dans le corpus.
- **Aucune** fuite de données entre profils sur le jeu de tests de droits d'accès.
- Un temps de réponse acceptable sur une machine de bureau (cible : moins de 20 secondes).

Les seuils seront ajustés après les premières mesures et la révision sera justifiée dans le journal des décisions.

## 10. Documents liés

- [ARCHITECTURE.md](ARCHITECTURE.md)
- [CATALOGUE_OUTILS.md](CATALOGUE_OUTILS.md)
- [CORPUS_JURIDIQUE.md](CORPUS_JURIDIQUE.md)
- [EVALUATION.md](EVALUATION.md)
- [PLAN_MEMOIRE.md](PLAN_MEMOIRE.md)
- [CALENDRIER.md](CALENDRIER.md)
- [JOURNAL_DECISIONS.md](JOURNAL_DECISIONS.md)
