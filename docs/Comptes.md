Permissions par rôle, telles que créées par `docs/scripts/init.sql` (régénéré le 2026-11-20).
Les comptes de démonstration (chef_consignation, tge…) ne figurent pas dans init.sql.

Permissions sans effet (`ligne:write`, `exercice:write`, `transfert:write`, `reaffectation:write`, `trimestre:display`) : supprimées le 2026-11-18.

Le CDFM voit tout ce que voit l'AFM. `direction:write` est réservée à l'ADMIN. Aménagements : `amenagement:read` (CDFM, OD), `virement:write` (CDFM), `amenagement:validate` (OD).

Nomenclature : `nomenclature:write` (écriture) est détenue par l'AFM et le CDFM uniquement.

REF
budget:create, dashboard:direction, direction:read, exercice:read, ligne:historique, ligne:read, nomenclature:read

DIRECTEUR
budget:create, budget:submit, dashboard:direction, direction:read, exercice:read, ligne:historique, ligne:read, nomenclature:read

AFM
budget:corriger-rejet, budget:create, budget:review, dashboard:global, direction:read, exercice:read, ligne:historique, ligne:read, menu:settings, nomenclature:read, nomenclature:write, prestataire:read, prestataire:write, saisie:hors-delai, scope:all-directions

CDFM
amenagement:read, budget:corriger-rejet, budget:create, budget:review, budget:submit, budget:transmit, cloture:read, cloture:visa-budget, dashboard:global, direction:read, exercice:read, ligne:historique, ligne:read, liquidation:read, liquidation:submit, liquidation:write, menu:settings, nomenclature:read, nomenclature:write, prestataire:read, prestataire:write, reporting:read, saisie:controle, saisie:hors-delai, scope:all-directions, virement:write

OD
amenagement:read, amenagement:validate, budget:validate, cloture:read, compte:read, dashboard:global, direction:read, exercice:display, exercice:read, ligne:historique, ligne:read, liquidation:read, liquidation:validate, nomenclature:read, reporting:read, scope:all-directions, trimestre:write

OP
budget:adopt, compte:read, dashboard:global, direction:read, exercice:read, ligne:historique, ligne:read, liquidation:approve, liquidation:read, nomenclature:read, reporting:read, scope:all-directions

TGE
cloture:read, cloture:visa-compte, compte:overdraft, compte:read, compte:validate, dashboard:compte, dashboard:global, direction:read, exercice:read, nomenclature:read, scope:all-directions

FONDE
cloture:read, cloture:visa-compte, compte:overdraft, compte:read, compte:validate, dashboard:compte, dashboard:global, direction:read, exercice:read, nomenclature:read, scope:all-directions

CDCF
compte:read, compte:submit, compte:write, dashboard:compte, dashboard:global, direction:read, exercice:read, nomenclature:read, scope:all-directions

ACF
compte:read, compte:write, dashboard:compte, direction:read, exercice:read, nomenclature:read

ADMIN (gestion IAM uniquement, pas d'accès métier ni au journal d'audit)
2fa:manage, dashboard:admin, direction:read, direction:write, menu:admin, poste:read, poste:write, role:read, role:write, scope:all-directions, user:read, user:write

AUDITOR (lecture seule : journal d'audit uniquement, sans accès aux données métier)
audit:read, dashboard:auditor, menu:supervision


## Compte dam (Ordonnateur Délégué) — deux configurations

Un seul profil est actif à la fois : les permissions effectives d'un compte sont celles de son profil actif (rôle principal à la connexion).
Les rôles OD et OP restent définis séparément ; seule l'attribution du rôle additionnel OP à dam change.
Avec cette attribution, dam passe d'un profil à l'autre depuis le menu de son compte, dans l'en-tête (« Passer au profil OP » / « Passer au profil OD »).

### 1. dam a uniquement le profil OD

Rôle principal : OD — aucun rôle additionnel.

amenagement:read, amenagement:validate, budget:validate, cloture:read, compte:read, dashboard:global, direction:read, exercice:display, exercice:read, ligne:read, liquidation:read, liquidation:validate, nomenclature:read, reporting:read, scope:all-directions, trimestre:write

Circuit :
- Budget : dam vise D2 → D3A (ou rejette D3B). L'adoption D3A → D4A (ou D4B) revient à l'OP (pdg).
- Liquidations : dam valide C2 → C3A (ou rejette C3B). L'approbation C3A → C4A (ou C4B) revient à l'OP (pdg).
- dam n'a ni budget:adopt ni liquidation:approve : il ne peut pas faire la dernière validation.

### 2. dam a les profils OD + OP

Rôle principal : OD — rôle additionnel : OP.

Permissions de chaque profil (une seule série active à la fois) : profil OD = celles de la configuration 1 ; profil OP = celles du rôle OP.
Union des deux, pour mémoire :

amenagement:read, amenagement:validate, budget:adopt, budget:validate, cloture:read, compte:read, dashboard:global, direction:read, exercice:display, exercice:read, ligne:read, liquidation:approve, liquidation:read, liquidation:validate, nomenclature:read, reporting:read, scope:all-directions, trimestre:write

Circuit :
- Sous le profil OD, dam vise D2 → D3A et valide C2 → C3A.
- Il passe ensuite au profil OP pour la dernière validation : D3A → D4A et C3A → C4A.
- Il n'existe pas de raccourci D2 → D4A ni C2 → C4A. Chaque étape est tracée sous son profil dans le journal d'audit.
- Si le rôle principal (OD) est désactivé, dam ne peut plus se connecter.

### Écarts constatés en base le 2026-10-16 (corrigés dans init.sql ; à vérifier sur une base existante)

- Rôle OD : a budget:adopt et liquidation:approve (à retirer, sinon la configuration 1 se comporte comme la 2) ;
  n'a pas liquidation:read (à ajouter, sinon dam ne voit plus les liquidations sans le rôle OP) ;
  a compte:submit, compte:validate, compte:write : retirés le 2026-10-28 (l'OD ne gère pas le compte ; compte:read seul,
  pour le solde affiché sur son tableau de bord, comme l'OP).
- Rôle ADMIN : audit:read et menu:supervision retirés le 2026-10-28 (journal d'audit réservé à l'AUDITOR).
- Rôle OP : a budget:validate et liquidation:validate (à retirer, sinon l'OP peut court-circuiter le visa de l'OD).
