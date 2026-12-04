# Journal des décisions

Chaque décision importante est consignée ici avec sa justification. Ce journal sert de matière première aux chapitres 3 et 7 du mémoire : le jury demande souvent « pourquoi avoir choisi ceci plutôt que cela ? ».

Format : date, décision, alternatives écartées, justification.

---

### 2026-12-03 — Sujet : assistant IA greffé sur SYGEFE

- **Décision** : le mémoire porte sur un assistant conversationnel intégré à SYGEFE, et non sur un projet indépendant.
- **Écarté** : un sujet nouveau sans lien avec le terrain professionnel.
- **Justification** : application réelle et maîtrisée, besoin métier avéré, autorisation de la hiérarchie obtenue. L'effort se concentre sur la partie IA.

### 2026-12-03 — Fusion avec le projet « RAG financière »

- **Décision** : le corpus de législation financière (lois, décrets, arrêtés, directives de l'UEMOA) devient la fonction F2 de l'assistant.
- **Justification** : un seul projet cohérent, qui relie la règle (le texte) et la situation (les données).

### 2026-12-03 — Périmètre figé à cinq fonctions

- **Décision** : F1 support, F2 législation, F3 rapports prévus, F4 rapports non prévus, F5 projections. Rien d'autre.
- **Justification** : le jury évalue la profondeur et la rigueur de l'évaluation plutôt que le nombre de fonctions. Les autres idées vont dans les perspectives.

### 2026-12-03 — Chiffres par outils, jamais par le modèle

- **Décision** : tout montant provient d'un outil en lecture seule. Pas de SQL libre généré par le modèle.
- **Écarté** : texte vers SQL libre (« text-to-SQL »).
- **Justification** : risque d'hallucination, contournement possible des droits, faible reproductibilité. Vérifié par l'expérience E4.

### 2026-12-03 — Modèle local

- **Décision** : modèle servi en local (Ollama).
- **Écarté** : API de modèles hébergés à l'étranger.
- **Justification** : souveraineté des données budgétaires de l'État.

### 2026-12-03 — Données fictives

- **Décision** : développement, évaluation et soutenance sur des données simulées (au moins trois exercices).
- **Justification** : confidentialité des données de la DGTCP. Plusieurs exercices sont nécessaires pour que les projections aient un sens.
