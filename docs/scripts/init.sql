-- ═══════════════════════════════════════════════════════════════════════════
-- GBUFET – Initialisation d'une base neuve (production comme développement)
-- ═══════════════════════════════════════════════════════════════════════════
-- Données de configuration indispensables au démarrage : permissions, directions,
-- postes, rôles et leurs permissions, statuts des circuits, configuration, et les
-- deux comptes de départ : l'administrateur et l'auditeur. Reprend la base de recette au 2026-10-26.
-- Plus les contraintes sur les montants (section 9), que Hibernate ne crée pas.
-- Aucun compte métier : l'administrateur les crée depuis l'écran Utilisateurs.
--
-- Procédure :
--   1. Créer la base vide : createdb -U postgres sygefe_db
--   2. Démarrer le backend une fois (profil prod ou dev) : Hibernate crée les tables
--   3. Exécuter ce script : pgAdmin (Query Tool → ouvrir le fichier → Exécuter)
--      ou psql -U postgres -d sygefe_db -f docs/scripts/init.sql
--   4. Charger la nomenclature : docs/scripts/nomenclature_etat.sql
--   5. Se connecter en admin (mot de passe provisoire Admin@2026) et en auditeur (Auditor@2026) :
--      chacun change aussitôt son mot de passe (publics tant qu'ils ne sont pas changés).
--      L'admin crée ensuite les comptes, puis l'exercice depuis l'interface (les trimestres
--      T1 à T4 sont créés avec l'exercice).
--   Le compte auditeur ne se gère pas depuis l'application : docs/scripts/auditeur.sql.
--
-- Rejouable : ce qui existe déjà n'est ni modifié ni dupliqué (ON CONFLICT / NOT EXISTS),
-- sauf les libellés des statuts des circuits (section 6), remis à jour à chaque exécution.
-- Tout ou rien : une erreur annule l'ensemble du script.
-- Ensuite, les rôles et permissions se gèrent uniquement depuis l'écran Rôles.

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Un seul exercice ouvert à la fois, garanti par la base (deux créations simultanées)
CREATE UNIQUE INDEX IF NOT EXISTS uk_exercice_ouvert ON exercices_budgetaires (statut) WHERE statut = 'OUVERT';

-- ═══ 1. PERMISSIONS ════════════════════════════════════════════════════════
INSERT INTO permissions (public_id, name, description, created_at, updated_at, created_by, deleted)
SELECT gen_random_uuid()::text, v.name, v.description, NOW(), NOW(), 'SYSTEM', false
FROM (VALUES
  ('2fa:manage',           'Gérer la double authentification'),
  ('audit:read',           'Consulter le journal d''audit'),
  ('amenagement:read',     'Voir l''écran des aménagements budgétaires'),
  ('amenagement:validate', 'Valider ou rejeter les aménagements budgétaires'),
  ('budget:adopt',         'Adopter définitivement le budget'),
  ('budget:corriger-rejet', 'Corriger une ligne budgétaire rejetée (nouvelle ligne à soumettre)'),
  ('budget:create',        'Saisir des prévisions budgétaires'),
  ('budget:review',        'Modifier ou supprimer une ligne saisie (D1) avant sa transmission ; imprimer l''état pour le comité de direction'),
  ('budget:submit',        'Soumettre des prévisions pour validation'),
  ('budget:transmit',      'Transmettre les prévisions saisies à l''OD (D1 vers D2)'),
  ('budget:validate',      'Viser ou rejeter les prévisions budgétaires soumises (D2)'),
  ('cloture:read',         'Voir l''écran des clôtures (trimestres et exercice)'),
  ('cloture:visa-budget',  'Viser la clôture d''un trimestre ou d''un exercice, côté budget'),
  ('cloture:visa-compte',  'Viser la clôture d''un exercice, côté compte Fonds d''Équipement'),
  ('compte:overdraft',     'Autoriser le dépassement du solde du compte Fonds d''Équipement'),
  ('compte:read',          'Lire le compte Fonds d''Équipement'),
  ('compte:submit',        'Soumettre des opérations du compte Fonds d''Équipement'),
  ('compte:validate',      'Valider des opérations du compte Fonds d''Équipement'),
  ('compte:write',         'Gérer le compte Fonds d''Équipement'),
  ('dashboard:admin',      'Voir le tableau de bord administration'),
  ('dashboard:auditor',    'Voir le tableau de bord supervision'),
  ('dashboard:compte',     'Accéder au tableau de bord du compte Fonds d''Équipement'),
  ('dashboard:direction',  'Voir le tableau de bord de direction'),
  ('dashboard:global',     'Voir le tableau de bord global'),
  ('direction:read',       'Lire les directions'),
  ('direction:write',      'Gérer les directions (Administrateur)'),
  ('exercice:display',     'Créer, modifier et clôturer les exercices budgétaires'),
  ('exercice:read',        'Lire les exercices budgétaires'),
  ('ligne:historique',     'Consulter l''historique d''une ligne budgétaire'),
  ('ligne:read',           'Lire les lignes budgétaires'),
  ('liquidation:approve',  'Approuver définitivement des liquidations'),
  ('liquidation:read',     'Lire les liquidations'),
  ('liquidation:submit',   'Soumettre des liquidations pour validation'),
  ('liquidation:validate', 'Valider des liquidations'),
  ('liquidation:write',    'Gérer les liquidations'),
  ('menu:admin',           'Accéder au menu Administration'),
  ('menu:settings',        'Accéder au menu Paramétrage système (nomenclature, prestataires)'),
  ('menu:supervision',     'Accéder au menu Supervision'),
  ('nomenclature:read',    'Lire la nomenclature budgétaire'),
  ('nomenclature:write',   'Gérer la nomenclature budgétaire'),
  ('poste:read',           'Lire les postes'),
  ('poste:write',          'Gérer les postes'),
  ('prestataire:read',     'Lire les prestataires'),
  ('prestataire:write',    'Gérer les prestataires'),
  ('reporting:read',       'Accéder au module de reporting'),
  ('role:read',            'Lire les rôles et permissions'),
  ('role:write',           'Gérer les rôles et permissions'),
  ('saisie:controle',      'Ouvrir et fermer les saisies budgétaires des directions'),
  ('saisie:hors-delai',    'Saisir des prévisions budgétaires saisies fermées'),
  ('scope:all-directions', 'Accéder aux données budgétaires de toutes les directions'),
  ('trimestre:write',      'Gérer l''ouverture et la fermeture des trimestres'),
  ('user:read',            'Lire les utilisateurs'),
  ('user:write',           'Gérer les utilisateurs'),
  ('virement:write',       'Saisir des aménagements (virements et réaffectations)')
) AS v(name, description)
ON CONFLICT (name) DO NOTHING;

-- ═══ 2. DIRECTIONS ═════════════════════════════════════════════════════════
INSERT INTO directions (public_id, code, name, active, created_at, updated_at, created_by, deleted)
SELECT gen_random_uuid()::text, v.code, v.name, true, NOW(), NOW(), 'SYSTEM', false
FROM (VALUES
  ('DG', 'Direction Générale'),
  ('DAM',   'Direction de l''Administration et du Matériel'),
  ('DCM',   'Direction de la Comptabilité Matière'),
  ('DGTCP', 'Direction Générale du Trésor et de la Comptabilité Publique'),
  ('DOFIP', 'Direction des Opérations Financières et du Portefeuille de l''Etat'),
  ('DSIT',  'Direction des Systèmes d''Information du Trésor'),
  ('RGE',   'Recette Générale de l''Etat'),
  ('TGE',   'Trésorerie Générale de l''État'),
  ('PGE',   'Paierie Générale de l''État'),
  ('ACCE',   'Agence Comptable Centrale de l''État'),
  ('ACDP',   'Agence Comptable de la Dette Publique'),
  ('CFPFP',   'Centre de Formation des Professions de Finances Publiques'),
  ('DELFIC',   'Direction des Etudes de la Législation Financière et Comptable'),
  ('IGT',   'Inspection Générale du Trésor'),
  ('DDPF',   'Direction de la Dette Publique et du Financement')
) AS v(code, name)
ON CONFLICT (code) DO NOTHING;

-- ═══ 3. POSTES ═════════════════════════════════════════════════════════════
INSERT INTO postes (public_id, code, name, description, active, created_at, updated_at, created_by, deleted)
SELECT gen_random_uuid()::text, v.code, v.name, NULL, true, NOW(), NOW(), 'SYSTEM', false
FROM (VALUES
  ('AGE', 'Agent d''étude'),
  ('CDI', 'Chef de division'),
  ('DIR', 'Directeur'),
  ('FON', 'FONDE'),
  ('INF', 'Informaticien'),
  ('SEC', 'Secrétaire')
) AS v(code, name)
ON CONFLICT (code) DO NOTHING;

-- ═══ 4. RÔLES ══════════════════════════════════════════════════════════════
INSERT INTO roles (public_id, name, description, active, created_at, updated_at, created_by, deleted)
SELECT gen_random_uuid()::text, v.name, v.description, true, NOW(), NOW(), 'SYSTEM', false
FROM (VALUES
  ('ACF',            'Agent Consignation des Fonds'),
  ('ADMIN',          'Administrateur'),
  ('AFM',            'Agent Finances et Matériel'),
  ('AUDITOR',        'Auditeur'),
  ('CDCF',           'Chef Division Consignation des Fonds'),
  ('CDFM',           'Chef Division Finances et Matériel'),
  ('DIRECTEUR',      'Directeur de direction'),
  ('FONDE',          'Fondé de pouvoir'),
  ('OD',             'Ordonnateur Délégué'),
  ('OP',             'Ordonnateur Principal'),
  ('REF',            'Référent budgétaire'),
  ('TGE',            'Trésorier Général de l''État')
) AS v(name, description)
ON CONFLICT (name) DO NOTHING;

-- ═══ 5. PERMISSIONS PAR RÔLE ═══════════════════════════════════════════════

-- REF : saisie des prévisions de sa direction (restreint à sa direction).
-- La soumission (D0 → D1) revient au directeur.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'budget:create', 'dashboard:direction', 'direction:read', 'exercice:read',
  'ligne:historique', 'ligne:read', 'nomenclature:read'
) WHERE r.name IN ('REF', 'DIRECTEUR')
ON CONFLICT DO NOTHING;

-- DIRECTEUR : comme REF, plus la soumission des brouillons de sa direction (D0 → D1)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'budget:submit'
) WHERE r.name = 'DIRECTEUR'
ON CONFLICT DO NOTHING;

-- AFM : études et renseignement des prix
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'budget:corriger-rejet', 'budget:create', 'budget:review', 'dashboard:global', 'direction:read',
  'exercice:read', 'ligne:historique', 'ligne:read', 'menu:settings',
  'nomenclature:read', 'nomenclature:write', 'prestataire:read', 'prestataire:write',
  'saisie:hors-delai', 'scope:all-directions'
) WHERE r.name = 'AFM'
ON CONFLICT DO NOTHING;

-- CDFM : soumission à l'OD (D1 → D2), liquidations, aménagements. Voit tout ce que voit l'AFM.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'budget:corriger-rejet', 'budget:create', 'budget:review', 'budget:submit', 'budget:transmit', 'cloture:read',
  'cloture:visa-budget', 'dashboard:global', 'amenagement:read',
  'direction:read', 'exercice:read', 'ligne:historique', 'ligne:read',
  'liquidation:read', 'liquidation:submit', 'liquidation:write', 'menu:settings',
  'nomenclature:read', 'nomenclature:write', 'prestataire:read', 'prestataire:write',
  'reporting:read', 'saisie:controle', 'saisie:hors-delai',
  'scope:all-directions', 'virement:write'
) WHERE r.name = 'CDFM'
ON CONFLICT DO NOTHING;

-- OD : visa (D2 → D3A/D3B, C2 → C3A/C3B). Ne gère pas le compte Fonds d'Équipement : compte:read
-- seulement, pour le solde affiché sur son tableau de bord (décision du 2026-10-28).
-- Aucun pouvoir de dernière validation : la délégation de l'OP se donne en attribuant à un
-- compte OD le rôle additionnel OP (écran Utilisateurs).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'amenagement:read', 'amenagement:validate', 'budget:validate', 'cloture:read', 'compte:read',
  'dashboard:global', 'direction:read', 'exercice:display', 'exercice:read',
  'ligne:historique', 'ligne:read', 'liquidation:read', 'liquidation:validate',
  'nomenclature:read', 'reporting:read', 'scope:all-directions', 'trimestre:write'
) WHERE r.name = 'OD'
ON CONFLICT DO NOTHING;

-- OP : dernière validation (D3A → D4A/D4B, C3A → C4A/C4B). Pas de visa :
-- sans budget:validate ni liquidation:validate, l'OP ne peut pas court-circuiter l'OD.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'budget:adopt', 'compte:read', 'dashboard:global', 'direction:read',
  'exercice:read', 'ligne:historique', 'ligne:read', 'liquidation:approve',
  'liquidation:read', 'nomenclature:read', 'reporting:read',
  'scope:all-directions'
) WHERE r.name = 'OP'
ON CONFLICT DO NOTHING;

-- TGE : validation des opérations du compte Fonds d'Équipement, autorisation des dépassements de solde.
-- FONDE (Fondé de pouvoir) : mêmes permissions que le TGE.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'cloture:read', 'cloture:visa-compte', 'compte:overdraft', 'compte:read', 'compte:validate',
  'dashboard:compte', 'dashboard:global',
  'direction:read', 'exercice:read', 'nomenclature:read', 'scope:all-directions'
) WHERE r.name IN ('TGE', 'FONDE')
ON CONFLICT DO NOTHING;

-- CDCF : saisie et soumission des opérations du compte de réserve
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'compte:read', 'compte:submit', 'compte:write', 'dashboard:compte', 'dashboard:global',
  'direction:read', 'exercice:read', 'nomenclature:read', 'scope:all-directions'
) WHERE r.name = 'CDCF'
ON CONFLICT DO NOTHING;

-- ACF : consultation et saisie sur le compte de réserve
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'compte:read', 'compte:write', 'dashboard:compte', 'direction:read', 'exercice:read',
  'nomenclature:read'
) WHERE r.name = 'ACF'
ON CONFLICT DO NOTHING;

-- ADMIN : gestion IAM uniquement (pas d'accès métier). Pas d'accès au journal d'audit :
-- la supervision contrôle l'administrateur, elle est réservée à l'AUDITOR (séparation des tâches).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  '2fa:manage', 'dashboard:admin', 'direction:read', 'direction:write',
  'menu:admin', 'poste:read', 'poste:write',
  'role:read', 'role:write', 'scope:all-directions', 'user:read', 'user:write'
) WHERE r.name = 'ADMIN'
ON CONFLICT DO NOTHING;

-- AUDITOR : menu Supervision uniquement (journal d'audit en lecture), aucun accès aux données métier.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
  'audit:read', 'dashboard:auditor', 'menu:supervision'
) WHERE r.name = 'AUDITOR'
ON CONFLICT DO NOTHING;

-- ═══ 6. STATUTS DES CIRCUITS DE VALIDATION ═════════════════════════════════
INSERT INTO t_budget_status (public_id, code, libelle, created_at, updated_at, created_by, deleted)
SELECT gen_random_uuid()::text, v.code, v.libelle, NOW(), NOW(), 'SYSTEM', false
FROM (VALUES
  ('D0',  'Brouillon'),
  ('D1',  'Soumis pour étude'),
  ('D2',  'Soumis à l''Ordonnateur Délégué'),
  ('D3A', 'Validé par l''Ordonnateur Délégué'),
  ('D3B', 'Rejeté par l''Ordonnateur Délégué'),
  ('D4A', 'Adopté'),
  ('D4B', 'Rejeté par l''Ordonnateur Principal')
) AS v(code, libelle)
ON CONFLICT (code) DO UPDATE SET libelle = EXCLUDED.libelle, updated_at = NOW();

INSERT INTO t_liquidation_statuts (public_id, code, libelle, created_at, updated_at, created_by, deleted)
SELECT gen_random_uuid()::text, v.code, v.libelle, NOW(), NOW(), 'SYSTEM', false
FROM (VALUES
  ('C1',  'Brouillon'),
  ('C2',  'Soumis à l''ordonnateur délégué'),
  ('C3A', 'Validé par l''ordonnateur délégué'),
  ('C3B', 'Rejeté par l''ordonnateur délégué'),
  ('C4A', 'Adopté'),
  ('C4B', 'Rejeté par l''ordonnateur principal'),
  ('C4T', 'En attente d''autorisation du TGE'),
  ('C4R', 'Rejetée par le TGE (dépassement refusé)')
) AS v(code, libelle)
ON CONFLICT (code) DO UPDATE SET libelle = EXCLUDED.libelle, updated_at = NOW();

-- ═══ 7. CONFIGURATION ══════════════════════════════════════════════════════
-- Double authentification désactivée au départ : l'administrateur l'active depuis l'écran
-- une fois l'envoi des emails vérifié (sinon les codes de connexion n'arrivent pas).
INSERT INTO app_config (config_key, config_value)
VALUES ('twofa.enabled', 'false')
ON CONFLICT (config_key) DO NOTHING;

-- ═══ 8. COMPTE ADMINISTRATEUR ══════════════════════════════════════════════
-- Seul compte créé ici. Mot de passe provisoire public : changement imposé à la première
-- connexion (first_login), à faire dès l'initialisation.
INSERT INTO users (
  public_id, username, password, matricule, last_name, first_name, email, phone_number,
  poste_id, direction_id, role_id, active, first_login, failed_login_attempts,
  created_at, updated_at, created_by, deleted
)
SELECT
  gen_random_uuid()::text, 'admin', crypt('Admin@2026', gen_salt('bf', 10)), 'ADMIN001',
  'ADMINISTRATEUR', 'Système', 'admin@tresorpublic.gouv.tg', NULL,
  (SELECT id FROM postes     WHERE code = 'INF'),
  (SELECT id FROM directions WHERE code = 'DSIT'),
  (SELECT id FROM roles      WHERE name = 'ADMIN'),
  true, true, 0, NOW(), NOW(), 'SYSTEM', false
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

-- Auditeur : seul compte AUDITOR. L'application ne permet pas de le modifier ni d'attribuer ce rôle
-- (l'auditeur contrôle l'administrateur) : son cycle de vie se gère dans la base
-- (docs/scripts/auditeur.sql). Mot de passe provisoire Auditor@2026, à changer à la 1re connexion.
INSERT INTO users (
  public_id, username, password, matricule, last_name, first_name, email, phone_number,
  poste_id, direction_id, role_id, active, first_login, failed_login_attempts,
  created_at, updated_at, created_by, deleted
)
SELECT
  gen_random_uuid()::text, 'auditor', crypt('Auditor@2026', gen_salt('bf', 10)), 'AUDIT001',
  'ABIDJI GNASSINGBE', 'Tchaa', 'auditor@tresorpublic.gouv.tg', NULL,
  (SELECT id FROM postes     WHERE code = 'INF'),
  (SELECT id FROM directions WHERE code = 'DSIT'),
  (SELECT id FROM roles      WHERE name = 'AUDITOR'),
  true, true, 0, NOW(), NOW(), 'SYSTEM', false
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'auditor');

-- ═══ 9. CONTRAINTES SUR LES MONTANTS ═══════════════════════════════════════
-- Filet de sécurité sous les contrôles de l'application : aucun montant négatif ni nul
-- ne peut être enregistré, même par une requête SQL directe. Hibernate (ddl-auto update)
-- ne pose pas de CHECK sur une table existante, d'où ce script.
-- Base déjà en service : rejouer simplement tout ce script. S'il échoue ici, une ligne
-- existante viole la contrainte : la corriger d'abord (la transaction est annulée).
-- Le solde du compte de réserve n'a pas de contrainte : les dépassements autorisés par le TGE
-- peuvent le rendre négatif.
ALTER TABLE liquidations             DROP CONSTRAINT IF EXISTS chk_liquidation_montant_positif;
ALTER TABLE liquidations             ADD  CONSTRAINT chk_liquidation_montant_positif CHECK (montant > 0);
ALTER TABLE operations_compte        DROP CONSTRAINT IF EXISTS chk_operation_montant_positif;
ALTER TABLE operations_compte        ADD  CONSTRAINT chk_operation_montant_positif CHECK (montant > 0);
ALTER TABLE amenagements_budgetaires DROP CONSTRAINT IF EXISTS chk_amenagement_montant_positif;
ALTER TABLE amenagements_budgetaires ADD  CONSTRAINT chk_amenagement_montant_positif CHECK (montant > 0);

-- Une ligne peut tomber à zéro (crédit entièrement viré), jamais en dessous.
ALTER TABLE lignes_budgetaires       DROP CONSTRAINT IF EXISTS chk_ligne_montants_non_negatifs;
ALTER TABLE lignes_budgetaires       ADD  CONSTRAINT chk_ligne_montants_non_negatifs CHECK (
  montant_previsionnel >= 0 AND montant_execute >= 0 AND prix_unitaire >= 0 AND quantite >= 0
);

COMMIT;
