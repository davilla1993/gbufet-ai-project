# Circuits métier — GBUFET

---

## Vue d'ensemble

GBUFET implémente trois circuits de validation multi-niveaux :

| Circuit | Domaine | Transitions | Acteurs |
|---------|---------|-------------|---------|
| **C1** | Élaboration budgétaire | D0 → D4A/D4B | Directions (agent, directeur), AFM, CDFM, OD, OP |
| **C3** | Liquidation | C1 → C4A/C4B | CDFM, OD, OP |
| **C5** | Compte Fonds d'Équipement | Opérations crédit/débit | CDCF, ACF, TGE, Fondé de pouvoir |

---

## Circuit C1 — Élaboration Budgétaire

### Statuts et transitions

```
D0  Brouillon      ← un agent ou le directeur de la direction crée la ligne (budget:create)
     ↓ le directeur soumet pour étude (budget:submit)
D1  Soumis pour étude   ← AFM/CDFM créent directement en D1 (saisie:hors-delai) ;
                          une correction de ligne rejetée naît aussi en D1 (budget:corriger-rejet)
     ↓ CDFM soumet au visa OD (budget:transmit)
D2  Soumis OD
     ↓ OD valide (budget:validate)     ↓ OD rejette (motif obligatoire)
D3A Validé OD                         D3B Rejeté OD
     ↓ OP adopte (budget:adopt)         ↓ correction : nouvelle ligne liée (budget:corriger-rejet)
D4A Adopté        ← vision TGE, base des liquidations
     ↓ OP rejette (motif obligatoire)
D4B Rejeté par l'Ordonnateur Principal
```

### Règles métier

- Seules les lignes **D4A** (adoptées) peuvent recevoir des liquidations
- Le **motif de rejet** est obligatoire pour passer en D3B ou D4B
- Le motif est visible dans le détail de la ligne par tous les acteurs
- **Bulk actions** : CDFM/OD/OP peuvent changer le statut de plusieurs lignes simultanément
- Un exercice budgétaire peut être OUVERT ou CLOS — un seul exercice ouvert à la fois : la création d'un exercice est refusée tant qu'un autre est ouvert
- La **clôture d'un exercice** est une action explicite de l'OD, après les visas du CDFM et du TGE (voir « Clôtures à plusieurs visas ») ; elle est définitive (pas de réouverture)
- **Profil actif** : seules les permissions du profil actif comptent. Un OD avec le rôle additionnel OP vise (D2→D3A) sous le profil OD, puis passe au profil OP pour adopter (D3A→D4A) ; il n'existe pas de transition directe D2→D4A/D4B. Chaque étape est tracée sous son profil
- **Interdiction de traiter son propre dossier** : l'agent qui a créé une ligne ne peut ni la valider (D2→D3A) ni l'adopter (D3A→D4A). Le rejet de son propre dossier et la soumission restent permis
- **D0→D1 exige `budget:submit`** (DIRECTEUR, et CDFM pour les lignes de la DGTCP) : l'REF saisit des brouillons, son directeur les soumet
- **D1→D2 exige `budget:transmit`** (CDFM seul) : la direction s'arrête à D1, puis ne peut plus modifier ni supprimer la ligne (`budget:review`, AFM et CDFM)
- **Correction après rejet** (`budget:corriger-rejet`, AFM et CDFM) : à partir d'une ligne D3B ou D4B, une **nouvelle ligne** est créée (D1 pour l'AFM et le CDFM) (même direction, même exercice, champ `ligneOrigine`), avec les mêmes contrôles que la création (exercice ouvert, saisie ouverte ou `saisie:hors-delai`, imputation active de niveau 3, trimestres). La ligne rejetée garde statut et motif ; **une seule correction par ligne rejetée** (verrou sur la ligne d'origine, colonne unique en base). Une ligne de correction **ne se supprime pas** et **ne change ni de direction ni d'exercice** (refus serveur). Le statut initial suit la création : D1 avec `saisie:hors-delai`, sinon D0
- **Saisie du bureau du DAM** : l'AFM saisit pour toutes les directions et ses lignes naissent en D1 ; le CDFM garde `budget:submit` et les transmet. La case « Hors budget » distingue seulement ces lignes
- **Historique** (`ligne:historique`) : chaque action (création, modification, soumission, transmission, visa, adoption, rejets, correction) inscrit une photo de la ligne dans `lignes_budgetaires_historique`, dans la transaction de l'action, avec l'auteur et son profil actif. `GET /api/lignes-budgetaires/{id}/historique` rend la chaîne complète (lignes d'origine et corrections, quelle que soit la ligne ouverte), cloisonnée comme la lecture des lignes. La correction est réservée au bureau du DAM (AFM, CDFM), qui maîtrise les prix et la programmation : la plupart des rejets portent sur un prix ou sur le trimestre d'une activité, que la correction peut reprogrammer
- **Saisies fermées** : seuls les comptes portant `saisie:hors-delai` (AFM, CDFM) peuvent encore créer, modifier ou soumettre
- Les écritures de lignes exigent `budget:create`

### Permissions par transition

| Transition | Permission requise | Rôles habilités |
|-----------|-------------------|-----------------|
| Créer une ligne (D0) | `budget:create` | REF, DIRECTEUR, AFM, CDFM |
| Soumettre pour étude (D0→D1) | `budget:submit` | DIRECTEUR, CDFM |
| Soumettre (D1→D2) | `budget:transmit` | CDFM |
| Valider (D2→D3A) | `budget:validate` | OD |
| Rejeter (D2→D3B) | `budget:validate` | OD |
| Adopter (D3A→D4A) | `budget:adopt` | OP |
| Rejeter (D3A→D4B) | `budget:adopt` | OP |
| Corriger une ligne rejetée (D3B/D4B → nouvelle ligne, D1 avec saisie:hors-delai) | `budget:corriger-rejet` | AFM, CDFM |
| Consulter l'historique d'une ligne | `ligne:historique` | REF, DIRECTEUR, AFM, CDFM, OD, OP |

### Nomenclature budgétaire

Arbre à 3 niveaux versionnés :
```
Niveau 1 : Chapitre     (ex: 01 - Investissements)
    └─ Niveau 2 : Article   (ex: 01.01 - Équipements)
           └─ Niveau 3 : Paragraphe  (ex: 01.01.01 - Matériel informatique)
```

Versionnement : `BROUILLON` → `ACTIVE` → `ARCHIVEE`  
Une seule version peut être ACTIVE à la fois. Une nomenclature liée à des lignes ne peut pas être supprimée.

---

## Circuit C3 — Liquidation des dépenses

### Statuts et transitions

```
C1  Créée          ← le CDFM crée (liquidation:write)
     ↓ CDFM soumet (liquidation:submit)
C2  Soumise OD
     ↓ OD valide (liquidation:validate)    ↓ OD rejette (motif obligatoire)
C3A Validée OD                            C3B Rejetée OD
     ↓ OP approuve (liquidation:approve)    ↓ (retour vers CDFM)
C4A Adopté         ← imputation différée sur ligne budgétaire D4A
     ↓ OP rejette (motif obligatoire)
C4B Rejeté par l'ordonnateur principal
```

**Dépassement du solde du compte de réserve** — si, à l'approbation (→ C4A), le montant
dépasse le solde du Compte Fonds d'Équipement, la liquidation passe automatiquement en :

```
C4T En attente d'autorisation du TGE   ← rien n'est imputé (ni ligne, ni compte)
     ↓ TGE autorise (compte:overdraft)       ↓ TGE refuse (compte:overdraft, motif obligatoire)
C4A Adoptée — compte débité, solde négatif   C4R Rejetée par le TGE — définitif, motif « Dépassement refusé par le TGE : … »
```

### Règles métier

- La liquidation référence obligatoirement une **ligne budgétaire D4A**
- L'imputation sur la ligne (montantExecute) est faite **à l'approbation OP** (transition C3A→C4A)
- À l'approbation, si le montant dépasse le solde du compte de réserve : passage en **C4T** et demande
  d'autorisation au TGE (écran Compte Fonds d'Équipement). L'autorisation impute la ligne et débite
  le compte (solde négatif) ; le refus est un **rejet définitif (C4R)**, conservé et visible dans les liquidations
  rejetées et, pour le TGE, dans l'encadré « Dépassements refusés » de l'écran du compte. Rien n'ayant été imputé, le CDFM refait une liquidation une fois le compte approvisionné
- `disponibleAvant` et `disponibleApres` sont calculés et stockés à chaque liquidation
- **Types de liquidation** : `PRESTATION_EXTERNE` (prestataire externe) ou `DEPENSE_INTERNE`
- Pièces justificatives : `numeroBonCommande`, `numeroBonLivraison`, `numeroFacture`, `autrePiece`
- **Bulk actions** disponibles pour OD et OP
- **Profil actif** : seules les permissions du profil actif comptent. Un OD avec le rôle additionnel OP valide (C2→C3A) sous le profil OD, puis passe au profil OP pour approuver (C3A→C4A) ; il n'existe pas de transition directe C2→C4A/C4B. Chaque étape est tracée sous son profil
- **Interdiction de traiter son propre dossier** : l'agent qui a créé une liquidation ne peut ni la valider ni l'approuver. Le rejet de son propre dossier et la soumission restent permis
- La **clôture d'un trimestre** demande le visa du CDFM et plus aucun dossier en cours sur le trimestre (voir « Clôtures à plusieurs visas ») ; elle est refusée si le trimestre suivant est déjà clos. Les trimestres s'ouvrent dans l'ordre
- **Aménagements** : l'approbation de son propre aménagement est interdite (le rejet reste permis)

### Permissions par transition

| Transition | Permission requise | Rôles habilités |
|-----------|-------------------|-----------------|
| Créer (C1) | `liquidation:write` | CDFM |
| Soumettre (C1→C2) | `liquidation:submit` | CDFM |
| Valider (C2→C3A) | `liquidation:validate` | OD |
| Rejeter (C2→C3B) | `liquidation:validate` | OD |
| Approuver (C3A→C4A) | `liquidation:approve` | OP |
| Rejeter (C3A→C4B) | `liquidation:approve` | OP |
| Autoriser le dépassement (C4T→C4A) | `compte:overdraft` | TGE |
| Refuser le dépassement (C4T→C4R, motif) | `compte:overdraft` | TGE |

---

## Circuit C5 — Compte Fonds d'Équipement

### Structure

```
CompteReserveDTO
├── solde = totalCredits - totalDebits
├── totalCredits
└── totalDebits

OperationCompteDTO
├── typeOperation: 'CREDIT' | 'DEBIT'
├── montant, libelle, reference, dateOperation
├── soldeAvant, soldeApres
└── statutCode (avec workflow de validation propre)
```

### Flux opérationnel

- Les débits automatiques sont générés par les liquidations C4A validées (futur C4)
- Un débit automatique qui dépasse le solde exige l'autorisation préalable du TGE (statut C4T, voir circuit C3) ;
  les débits manuels restent bloqués au-delà du solde
- Les opérations manuelles CREDIT/DEBIT sont initiées par CDCF
- Confirmation obligatoire avant chaque opération
- Historique filtrable par date et type d'opération
- Le relevé affiche toutes les opérations dans l'ordre chronologique

### Accès

| Permission | Rôles |
|-----------|-------|
| `compte:read` | OD, OP, TGE, FONDE, CDCF, ACF |
| `compte:write` | CDCF, ACF |
| `compte:validate`, `compte:overdraft` | TGE, FONDE |

---

## Clôtures à plusieurs visas

Écran « Clôtures » (`/clotures`, permission `cloture:read`). L'OD reste seul à ouvrir et à clôturer ; il ne peut clôturer qu'après le visa des responsables concernés. Une clôture est définitive.

| Clôture | Visas requis | Prononcée par |
|---|---|---|
| Trimestre | CDFM (`cloture:visa-budget`) | OD (`trimestre:write`) |
| Exercice | CDFM (`cloture:visa-budget`) et TGE (`cloture:visa-compte`) | OD (`exercice:display`) |

**Tout doit être vidé.** Un dossier encore en cours fait refuser le visa et la clôture :

| Objet | Statuts « en cours » | Trimestre | Exercice |
|---|---|---|---|
| Ligne budgétaire | D1, D2, D3A (brouillons D0 exclus) | lignes rattachées au trimestre | toutes |
| Liquidation | C1, C2, C3A, C4T | liquidations du trimestre | toutes |
| Aménagement | en attente de l'OD | source ou cible rattachée au trimestre | tous |
| Opération du compte | FR1, FR2 | non concerné (solde annuel) | toutes |

**Règles**

- Les **brouillons des directions** (D0) ne bloquent ni visa ni clôture : une direction qui n'a pas soumis ses prévisions à temps en porte seule la conséquence
- Le visa est une **attestation** : il ne gèle pas la saisie. La clôture recompte les dossiers en cours au moment où l'OD la prononce
- Chacun atteste son périmètre : le CDFM les lignes, liquidations et aménagements ; le TGE les opérations du compte et les dépassements en attente (C4T)
- Un visa se pose sur un trimestre ou un exercice **ouvert** ; il est retirable par son auteur tant que la clôture n'est pas prononcée
- Clôture de l'exercice : en plus des deux visas, **aucun trimestre ne doit être ouvert** ; les trimestres jamais ouverts sont clôturés d'office
- Le **solde du compte Fonds d'Équipement** est reporté à la **création de l'exercice suivant**, depuis le dernier exercice clos
- **Non-cumul** : un compte ne peut pas détenir à la fois un visa et la clôture correspondante ; en plus, au moment de clôturer, le compte qui a posé un des visas est refusé (« celui qui vise ne clôture pas »)
- Journal d'audit : `VISA_CLOTURE`, `RETRAIT_VISA_CLOTURE`, `CLOTURER` (trimestre), `CLOSE_EXERCICE` ; refus : `VISA_CLOTURE_DENIED` (visa ou retrait refusé), `CLOTURE_DENIED` (clôture refusée)
- **Opérations simultanées** : la création d'une ligne, d'une liquidation, d'un aménagement ou d'une opération du compte et les clôtures prennent le verrou de l'exercice ; une clôture attend la création en cours et la compte. Un index unique en base garantit un seul exercice ouvert
- « À traiter » de l'OD : trimestre ou exercice visé, prêt à être clôturé

---

## Suivi budgétaire

### Indicateurs de suivi trimestriel

| Taux exécution | Couleur | Signification |
|---------------|---------|---------------|
| < 30% | Rouge | Sous-exécution critique |
| 30% - 70% | Orange | Exécution partielle |
| > 70% | Vert | Bonne exécution |


---

## Supervision & Audit

Toutes les actions métier (créations, modifications, changements de statut) sont tracées dans le journal d'audit :

```typescript
AuditLogDTO {
  username, action, entityType, entityId,
  details, ipAddress, actionDate,
  status: 'SUCCESS' | 'FAILED', errorMessage?
}
```

Le monitoring technique (statut up/down, requêtes, logs applicatifs) est
assuré séparément par Spring Boot Admin — voir `docs/ARCHITECTURE.md#monitoring-spring-boot-admin`.