# Corpus juridique

C'est l'apport du projet « RAG financière ». La qualité des réponses de F2 dépend d'abord de la qualité de ce corpus, avant celle du modèle.

## 1. Textes à réunir

À compléter au fil de la collecte. Pour chaque texte : référence exacte, date, source, format reçu.

| Catégorie | Exemples | Priorité |
|---|---|---|
| Directives de l'UEMOA | Directives relatives aux lois de finances, au règlement général sur la comptabilité publique, à la nomenclature budgétaire de l'État, au plan comptable de l'État, au tableau des opérations financières de l'État | Haute |
| Lois | Loi organique relative aux lois de finances (transposition), lois de finances de l'année et rectificatives | Haute |
| Décrets | Règlement général sur la gestion budgétaire et la comptabilité publique, nomenclature budgétaire, organisation de la DGTCP | Haute |
| Arrêtés | Arrêtés d'application : procédures d'exécution, délégations, Fonds d'Équipement | Moyenne |
| Circulaires et notes | Circulaires d'exécution budgétaire | Basse (si le temps le permet) |

**Source** : textes publics uniquement (Journal officiel, site de l'UEMOA, sites institutionnels). Aucun document interne non publié.

## 2. Chaîne de préparation

```
Collecte → Extraction du texte → Nettoyage → Découpage par article → Métadonnées → Plongements → Index
```

| Étape | Détail | Point d'attention |
|---|---|---|
| Extraction | PDF textuels : extraction directe. PDF scannés : OCR en français | Contrôler la qualité de l'OCR sur un échantillon (taux d'erreurs) |
| Nettoyage | Retrait des en-têtes et pieds de page, numéros de page, césures | Ne pas casser la numérotation des articles |
| Découpage | **Un passage = un article.** Un article long est découpé en alinéas, avec le titre de l'article répété | Le découpage en blocs de taille fixe est la référence de comparaison dans l'évaluation |
| Métadonnées | Voir section 3 | Indispensables pour citer et filtrer |
| Plongements | Modèle multilingue | Le même modèle pour les questions et les passages |

## 3. Métadonnées de chaque passage

| Champ | Exemple |
|---|---|
| `type_texte` | directive, loi, décret, arrêté, circulaire |
| `reference` | Directive n° …/2009/CM/UEMOA |
| `intitule` | Relative aux lois de finances |
| `date_texte` | 2009-06-26 |
| `titre` / `chapitre` / `section` | Hiérarchie du texte |
| `article` | Article 21 |
| `statut` | en vigueur, modifié, abrogé |
| `modifie_par` / `abroge_par` | Référence du texte postérieur, le cas échéant |
| `source` | URL ou référence de publication |

Le **statut** est essentiel : l'assistant ne doit pas présenter comme applicable un article abrogé. Par défaut, la recherche ne renvoie que des textes en vigueur. Elle signale l'existence d'une version antérieure si la question porte sur l'historique.

## 4. Documentation de SYGEFE (F1)

Même chaîne, sans OCR :

- `docs/USER_GUIDE.md` (source de référence), `docs/WORKFLOWS.md`, `docs/formation/GUIDE_EXPLOITATION.md` ;
- découpage par section (titres Markdown) ;
- métadonnées : document, section, profils concernés.

Ces documents évoluent avec SYGEFE. L'ingestion doit pouvoir être relancée simplement pour rester à jour.

## 5. Suivi de la collecte

| Texte | Référence | Obtenu | Format | OCR | Découpé | Indexé |
|---|---|---|---|---|---|---|
| | | | | | | |
