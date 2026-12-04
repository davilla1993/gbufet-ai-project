# Plan du mémoire (proposition)

**Titre provisoire** : *Conception et évaluation d'un assistant conversationnel fiable pour la gestion budgétaire publique : RAG et appel d'outils appliqués à SYGEFE (DGTCP, Togo)*

Volume indicatif : 60 à 80 pages hors annexes. À adapter aux consignes de l'établissement.

---

**Introduction générale** (3-4 p.)
Contexte, problématique, objectifs, démarche, annonce du plan.

## Partie I — Contexte et état de l'art

**Chapitre 1 — Gestion budgétaire publique et SYGEFE** (8-10 p.)
- Cadre des finances publiques au Togo et dans l'UEMOA
- Le Fonds d'Équipement du Trésor et son cycle budgétaire
- SYGEFE : fonctions, profils, circuits, architecture
- Les besoins identifiés : appropriation, réglementation, accès à l'information

**Chapitre 2 — Grands modèles de langage et génération augmentée** (12-15 p.)
- Les grands modèles de langage : principes, forces, limites (hallucinations)
- La génération augmentée par recherche (RAG) : plongements, bases vectorielles, recherche hybride, découpage
- L'appel d'outils et les agents
- Le RAG appliqué au domaine juridique : spécificités
- Les modèles locaux : souveraineté, quantification, compromis
- L'évaluation des systèmes RAG (RAGAS, LLM-as-a-judge)
- Travaux similaires et positionnement

## Partie II — Conception et réalisation

**Chapitre 3 — Analyse et conception** (10-12 p.)
- Exigences fonctionnelles (F1 à F5) et non fonctionnelles (fiabilité, droits, souveraineté)
- Architecture et justification des choix
- Sécurité : relais d'identité, lecture seule, menaces d'injection
- Catalogue des outils

**Chapitre 4 — Constitution des corpus et des données** (8-10 p.)
- Le corpus juridique : collecte, OCR, découpage par article, métadonnées de statut
- La documentation de SYGEFE
- Le générateur de données fictives : principes et réalisme

**Chapitre 5 — Réalisation** (8-10 p.)
- Le service IA, l'orchestration, les garde-fous
- Le module de projection
- L'intégration dans SYGEFE (backend et interface)
- Captures de l'assistant en fonctionnement

## Partie III — Évaluation et discussion

**Chapitre 6 — Protocole et résultats** (10-12 p.)
- Jeux de questions, métriques, notation
- Résultats par fonction
- Expériences comparatives E1 à E6
- Analyse des erreurs : exemples commentés

**Chapitre 7 — Discussion** (4-6 p.)
- Apports, limites (données fictives, taille du corpus, matériel)
- Conditions d'un passage en production à la DGTCP
- Considérations éthiques et responsabilité

**Conclusion générale et perspectives** (3 p.)
Les idées volontairement écartées du périmètre trouvent leur place ici.

**Annexes** : extraits du jeu d'évaluation, grille de notation, liste du corpus, catalogue complet des outils, guide d'installation.
