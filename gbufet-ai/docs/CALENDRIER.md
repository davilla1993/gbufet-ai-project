# Calendrier

**Hypothèses** : travail à temps plein à la DGTCP et Master 2 en parallèle, soit environ **6 à 8 heures par semaine** sur ce projet. Objectif : **un système évalué fin juin 2027**, rédaction terminée fin août, soutenance en septembre-octobre 2027. L'été sert de marge.

| Phase | Période | Contenu | Livrable |
|---|---|---|---|
| **0. Cadrage** | Décembre 2026 | Note de cadrage, validation par l'encadreur, mise en place de l'environnement (Python, Ollama, pgvector) | Cadrage validé, premier « bonjour » d'un modèle local |
| **1. Fondations** | Janvier 2027 | Générateur de données fictives (3 exercices au moins). Rédaction des jeux de questions Q-DOC et Q-RAP. Lecture pour l'état de l'art | Données fictives, premiers jeux de questions |
| **2. Corpus** | Février - mars 2027 | Collecte des textes juridiques, OCR, découpage par article, métadonnées. Ingestion de la documentation SYGEFE. Jeu Q-JUR | Corpus indexé, Q-JUR |
| **3. F1 + F2** | Mars - avril 2027 | Service FastAPI, recherche hybride, réponses sourcées. Premières mesures, expériences E1 à E3 | Support et législation fonctionnels et mesurés |
| **4. F3 + F4** | Avril - mai 2027 | Outils de données, relais du jeton, point d'entrée Spring, permission `assistant:use`. Jeux Q-ADH et Q-DRO | Chiffres fiables, droits vérifiés |
| **5. F5 + interface** | Mai - juin 2027 | Module de projection, panneau Angular, contrôle final des réponses | Prototype complet |
| **6. Évaluation complète** | Juin 2027 | Toutes les campagnes, expériences E4 à E6, analyse des erreurs | **Système évalué** |
| **7. Rédaction** | Juillet - août 2027 | Chapitres 3 à 7. Les chapitres 1 et 2 sont rédigés au fil de l'eau dès janvier | Mémoire complet |
| **8. Soutenance** | Septembre 2027 | Relecture, support de présentation, répétitions, démonstration de secours (vidéo) | Prêt pour le jury |

## Règles

- **Rédiger au fil de l'eau.** Chaque phase alimente [JOURNAL_DECISIONS.md](JOURNAL_DECISIONS.md) et un brouillon du chapitre correspondant.
- **Une phase en retard ne déborde pas sur le périmètre.** On réduit l'ambition de la phase (par exemple moins de textes juridiques), jamais la rigueur de l'évaluation.
- **Point mensuel** avec l'encadreur, à partir de janvier.
- **Démonstration de secours** : une vidéo enregistrée de l'assistant, au cas où la machine ferait défaut le jour J.
