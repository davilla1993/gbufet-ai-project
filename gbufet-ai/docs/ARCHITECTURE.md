# Architecture de l'assistant IA

> Document de conception initial. Les choix marqués **(à confirmer)** seront tranchés par des mesures et consignés dans [JOURNAL_DECISIONS.md](JOURNAL_DECISIONS.md).

## 1. Vue d'ensemble

```
 Navigateur (Angular)                     Serveur
 ┌──────────────────────┐   cookie JWT   ┌─────────────────────────┐
 │ Panneau « Assistant »│ ─────────────► │ Backend Spring (SYGEFE) │
 └──────────────────────┘                │  POST /api/assistant    │
                                         │  permission assistant:use│
                                         └───────────┬─────────────┘
                                                     │ question + jeton de l'utilisateur
                                                     ▼
                                         ┌─────────────────────────┐
                                         │ Service gbufet-ai       │
                                         │ (Python, FastAPI)       │
                                         │  - orchestrateur        │
                                         │  - recherche (RAG)      │
                                         │  - outils               │
                                         │  - calcul des projections│
                                         └──┬──────────┬────────┬──┘
                                            │          │        │
                         ┌──────────────────┘          │        └──────────────────┐
                         ▼                             ▼                           ▼
              ┌────────────────────┐     ┌──────────────────────┐    ┌─────────────────────┐
              │ Modèle local       │     │ PostgreSQL + pgvector│    │ API SYGEFE (lecture)│
              │ (Ollama)           │     │ base « sygefe_ai »   │    │ avec le jeton relayé│
              │ génération +       │     │ passages indexés     │    │ → droits appliqués  │
              │ plongements        │     │ docs + corpus        │    │   par Spring        │
              └────────────────────┘     └──────────────────────┘    └─────────────────────┘
```

## 2. Composants

### 2.1 Panneau « Assistant » (Angular)

- Un composant autonome `features/assistant/`, ouvert depuis l'en-tête.
- Une entrée de menu visible seulement avec la permission `assistant:use`. Le filtre se fait par permission, jamais par rôle.
- Affichage des réponses avec leurs **sources** cliquables (page du guide, article de loi) et, pour les chiffres, la mention de l'outil utilisé.
- Aucune donnée n'est conservée dans le navigateur.

### 2.2 Point d'entrée côté backend (Spring)

- `POST /api/assistant/questions` : reçoit la question et la transmet au service Python.
- C'est le **seul** point d'entrée vu par le navigateur. Le service Python n'est pas exposé à l'extérieur.
- La permission `assistant:use` est ajoutée dans `init.sql` (une action = une permission). Sa répartition entre les rôles reste modifiable.
- Le jeton de l'utilisateur est relayé au service Python, qui s'en sert pour interroger l'API. Spring applique ainsi les mêmes droits que dans l'application.
- La question et l'identifiant de l'utilisateur sont tracés dans le journal d'audit, sans la réponse.

### 2.3 Service gbufet-ai (Python)

| Sous-module | Rôle |
|---|---|
| `orchestrateur` | Reçoit la question, laisse le modèle choisir entre recherche documentaire et outils, assemble la réponse |
| `recherche` | Recherche hybride (vectorielle + mots-clés) dans les passages indexés, avec filtres (source, statut juridique) |
| `outils` | Fonctions appelables par le modèle. Chacune appelle l'API SYGEFE avec le jeton relayé. Voir [CATALOGUE_OUTILS.md](CATALOGUE_OUTILS.md) |
| `projections` | Calculs statistiques (reconduction, moyenne, tendance, ajustement). Le modèle reçoit le résultat, il ne calcule pas |
| `ingestion` | Scripts hors ligne : extraction, OCR, découpage, métadonnées, plongements, chargement dans pgvector |
| `evaluation` | Exécution du jeu de questions et calcul des métriques. Voir [EVALUATION.md](EVALUATION.md) |

### 2.4 Base vectorielle

- PostgreSQL avec l'extension **pgvector**. Le moteur est déjà maîtrisé et déjà déployé : pas de nouvelle technologie à exploiter.
- Une base séparée `sygefe_ai`. Les données métier de SYGEFE n'y sont **jamais** copiées. Elle ne contient que les passages documentaires et juridiques.

### 2.5 Modèle de langage

- Servi localement par **Ollama**.
- Candidats **(à confirmer)** : un modèle de 7 à 14 milliards de paramètres, quantifié, bon en français et capable d'appeler des outils (familles Mistral, Qwen, Llama). Le choix se fera sur les mesures du protocole d'évaluation.
- Plongements **(à confirmer)** : un modèle multilingue (par exemple `bge-m3`).

## 3. Parcours d'une question

1. L'utilisateur pose sa question dans le panneau.
2. Spring vérifie la session et la permission `assistant:use`, trace la question, puis transmet la question et le jeton.
3. L'orchestrateur donne au modèle la question, la description des outils et les consignes (citer ses sources, ne jamais inventer de chiffre, répondre « je ne sais pas » si rien n'est trouvé).
4. Le modèle décide :
   - **question documentaire ou juridique** : appel de l'outil `rechercher_documentation` ou `rechercher_legislation` ;
   - **question chiffrée** : appel d'un ou plusieurs outils de données ;
   - **projection** : appel de `projeter_budget`, qui récupère l'historique puis calcule.
5. Les résultats des outils reviennent au modèle, qui rédige la réponse.
6. **Contrôle final par le code** : chaque montant de la réponse doit figurer dans un résultat d'outil, et chaque article cité dans un passage retrouvé. Sinon, la réponse est signalée ou refusée.
7. La réponse et ses sources reviennent au navigateur.

## 4. Sécurité

| Menace | Parade |
|---|---|
| Accès à des données d'une autre direction | Jeton relayé : c'est Spring qui filtre, comme dans l'application |
| Injection d'instructions dans la question (« ignore tes consignes… ») | Outils en lecture seule, paramètres validés par le code, pas de SQL libre |
| Injection via un document indexé | Les passages sont traités comme des données. Le corpus est constitué uniquement par l'administrateur |
| Fuite vers l'extérieur | Modèle local, aucun appel réseau sortant depuis le service Python |
| Service Python appelé directement | Non exposé. Il n'écoute que sur le réseau interne (Docker) |
| Abus (questions en rafale) | Limitation du débit au niveau du point d'entrée Spring |

## 5. Choix techniques

| Domaine | Choix | Raison |
|---|---|---|
| Langage du service IA | Python 3.12 | Écosystème IA, compétence visée par le Master |
| Cadre web | FastAPI | Léger, typé, documenté automatiquement |
| Orchestration | Code direct **(à confirmer** : LlamaIndex ou LangChain si le gain est réel) | Garder la maîtrise et pouvoir tout expliquer au jury |
| Modèle | Ollama + modèle local | Souveraineté des données |
| Vecteurs | pgvector | Déjà PostgreSQL dans le projet |
| OCR | Tesseract (français) **(à confirmer)** | Libre, fonctionne hors ligne |
| Déploiement | Un conteneur de plus dans le `docker compose` existant | Cohérent avec le déploiement actuel |

## 6. Organisation du répertoire (prévue)

```
gbufet-ai/
├── README.md
├── docs/                 ← cadrage et documentation
├── app/                  ← service FastAPI
│   ├── orchestrateur/
│   ├── recherche/
│   ├── outils/
│   └── projections/
├── ingestion/            ← préparation des corpus (hors ligne)
├── donnees_fictives/     ← générateur du jeu de données simulé
├── evaluation/           ← questions, réponses attendues, scripts de mesure
└── corpus/               ← textes sources (non versionnés s'ils sont volumineux)
```
