# Catalogue des outils

Les outils sont les **seules** voies par lesquelles le modèle obtient de l'information. Chaque outil :

- est une fonction Python à paramètres typés et validés par le code ;
- est **en lecture seule** ;
- interroge l'API SYGEFE avec le **jeton de l'utilisateur**, qui applique ses droits ;
- renvoie des données structurées (JSON), jamais du texte libre à interpréter.

> Liste initiale. Elle sera ajustée pendant la phase 3. Les endpoints SYGEFE existants sont réutilisés en priorité. Ceux qui manquent seront ajoutés côté backend, en lecture seule, chacun avec sa permission.

## 1. Outils documentaires (F1, F2)

| Outil | Paramètres | Renvoie |
|---|---|---|
| `rechercher_documentation` | `question`, `nb_passages` | Passages des guides SYGEFE avec leur source (document, section) |
| `rechercher_legislation` | `question`, `type_texte?` (loi, décret, arrêté, directive), `en_vigueur_seulement` (par défaut : oui), `nb_passages` | Passages juridiques avec texte, article, date et statut |

## 2. Outils de données (F3, F4)

| Outil | Paramètres | Renvoie | Endpoint SYGEFE |
|---|---|---|---|
| `lister_exercices` | — | Exercices accessibles et leur statut | `/api/exercices` |
| `lister_directions` | — | Directions visibles par l'utilisateur | `/api/directions` |
| `chercher_compte` | `libelle` | Comptes de la nomenclature correspondants | `/api/nomenclatures` |
| `etat_execution` | `exercice`, `trimestre?`, `direction?`, `compte?` | Crédits ouverts, liquidés, disponibles, taux | `/sum-annuelle`, `/sum-trimestre`, `/stats` (à vérifier) |
| `lister_liquidations` | `exercice`, `statut?`, `direction?`, `prestataire?`, `periode?`, `limite` | Liste paginée | `/api/liquidations` |
| `lister_rejets` | `exercice`, `type` (ligne, liquidation, dépassement), `periode?` | Rejets avec leur motif | `/depassements/refuses` et autres (à vérifier) |
| `situation_compte_reserve` | `exercice` | Solde et opérations | `/api/compte-reserve/{exercice}/releve` |
| `historique_ligne` | `ligne` | Événements d'une ligne budgétaire | `/api/lignes-budgetaires/{id}/historique` |

### Rapports non prévus (F4)

F4 n'a pas d'outil propre : le modèle **combine** les outils ci-dessus. Si cette combinaison devient trop lourde, on ajoutera un outil d'agrégation unique et contrôlé :

| Outil | Paramètres | Garde-fous |
|---|---|---|
| `agreger_execution` | `exercice(s)`, `mesure` (crédits ouverts, liquidé, disponible, taux), `regrouper_par` (direction, compte, trimestre, prestataire), `filtres` | Valeurs autorisées en liste fermée. Pas de SQL. Droits appliqués par l'API |

**Pas de SQL libre généré par le modèle.** Ce choix sera justifié dans le mémoire : il garantit la sécurité, l'application des droits et la reproductibilité.

## 3. Outil de projection (F5)

| Outil | Paramètres | Renvoie |
|---|---|---|
| `projeter_budget` | `compte` ou `libelle`, `direction?`, `exercice_cible`, `methode?` | Montant projeté, fourchette, méthode, hypothèses, historique utilisé |

Méthodes proposées, toutes calculées par le code :

| Méthode | Principe | Quand l'utiliser |
|---|---|---|
| Reconduction | Montant liquidé du dernier exercice | Un seul exercice disponible |
| Moyenne | Moyenne des exercices disponibles | Dépenses stables |
| Tendance linéaire | Régression sur les exercices | Au moins 3 exercices, évolution régulière |
| Ajustement | Une des méthodes ci-dessus × (1 + taux d'inflation paramétré) | Toujours proposé en complément |

Règles :

- La réponse affiche **toujours** la méthode, le nombre d'exercices utilisés et les hypothèses.
- S'il y a moins de données que la méthode n'en demande, l'outil se rabat sur une méthode plus simple et le signale.
- Les montants sont arrondis et exprimés en FCFA.
