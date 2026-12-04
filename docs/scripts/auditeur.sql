-- ═══════════════════════════════════════════════════════════════════════════
-- SYGEFE – Gestion du compte auditeur (hors de l'application)
-- ═══════════════════════════════════════════════════════════════════════════
-- L'auditeur contrôle les actions de l'administrateur : l'application ne permet pas à
-- l'administrateur de modifier ce compte (profil, état, mot de passe, déverrouillage),
-- d'attribuer le rôle Auditeur, ni de changer les permissions de ce rôle.
-- Ces opérations relèvent de l'équipe en charge de la base de données, avec ce script.
--
-- Exécution : psql -v ON_ERROR_STOP=1 -U postgres -d sygefe_db -f docs/scripts/auditeur.sql \
--               -v login=auditor -v action=<action> [paramètres ci-dessous]
--
-- Actions (variable action) :
--   reinitialiser   Nouveau mot de passe provisoire, à changer à la connexion suivante.
--                   -v mot_de_passe='…'   (8 caractères min. : majuscule, minuscule, chiffre, spécial)
--   deverrouiller   Lève le verrou posé après des mots de passe incorrects.
--   desactiver      Le compte ne peut plus se connecter (départ du titulaire).
--   activer         Rétablit un compte désactivé.
--   modifier        Change le titulaire ou ses coordonnées (seuls les paramètres fournis changent ;
--                   « - » pour ne rien changer) :
--                   -v nom='…' -v prenom='…' -v email='…' -v telephone='…'
--
-- Chaque action ferme les sessions ouvertes du compte et est tracée dans le journal d'audit
-- (utilisateur « SYSTEM », action AUDITOR_<ACTION>).
-- Exemple : psql … -f docs/scripts/auditeur.sql -v login=auditor -v action=reinitialiser -v mot_de_passe='Provisoire@2027'

\set ON_ERROR_STOP on
\if :{?login}
\else
  \echo 'Paramètre manquant : -v login=<identifiant du compte auditeur>'
  \quit
\endif
\if :{?action}
\else
  \echo 'Paramètre manquant : -v action=reinitialiser|deverrouiller|desactiver|activer|modifier'
  \quit
\endif
\if :{?mot_de_passe}
\else
  \set mot_de_passe ''
\endif
\if :{?nom}
\else
  \set nom '-'
\endif
\if :{?prenom}
\else
  \set prenom '-'
\endif
\if :{?email}
\else
  \set email '-'
\endif
\if :{?telephone}
\else
  \set telephone '-'
\endif

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Le compte doit exister et porter le rôle Auditeur (ce script ne touche à aucun autre compte)
SELECT set_config('sygefe.login', :'login', true),
       set_config('sygefe.action', :'action', true),
       set_config('sygefe.mot_de_passe', :'mot_de_passe', true),
       set_config('sygefe.nom', :'nom', true),
       set_config('sygefe.prenom', :'prenom', true),
       set_config('sygefe.email', :'email', true),
       set_config('sygefe.telephone', :'telephone', true) \gset ignore_

DO $$
DECLARE
  v_login   text := current_setting('sygefe.login');
  v_action  text := current_setting('sygefe.action');
  v_mdp     text := current_setting('sygefe.mot_de_passe');
  v_nom     text := current_setting('sygefe.nom');
  v_prenom  text := current_setting('sygefe.prenom');
  v_email   text := current_setting('sygefe.email');
  v_tel     text := current_setting('sygefe.telephone');
  v_user    users%ROWTYPE;
  v_details text;
BEGIN
  SELECT u.* INTO v_user FROM users u JOIN roles r ON r.id = u.role_id
   WHERE u.username = v_login AND r.name = 'AUDITOR' AND u.deleted = false;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'Aucun compte auditeur « % » (rôle principal AUDITOR)', v_login;
  END IF;

  CASE v_action
    WHEN 'reinitialiser' THEN
      IF length(v_mdp) < 8 OR v_mdp !~ '[a-z]' OR v_mdp !~ '[A-Z]' OR v_mdp !~ '[0-9]' OR v_mdp !~ '[^A-Za-z0-9]' THEN
        RAISE EXCEPTION 'Mot de passe refusé : 8 caractères minimum, avec majuscule, minuscule, chiffre et caractère spécial';
      END IF;
      UPDATE users SET password = crypt(v_mdp, gen_salt('bf', 10)), first_login = true,
                       failed_login_attempts = 0, locked_until = NULL
       WHERE id = v_user.id;
      v_details := 'Mot de passe provisoire redéfini (à changer à la connexion)';
    WHEN 'deverrouiller' THEN
      UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE id = v_user.id;
      v_details := 'Compte déverrouillé';
    WHEN 'desactiver' THEN
      UPDATE users SET active = false WHERE id = v_user.id;
      v_details := 'Compte désactivé';
    WHEN 'activer' THEN
      UPDATE users SET active = true WHERE id = v_user.id;
      v_details := 'Compte réactivé';
    WHEN 'modifier' THEN
      UPDATE users SET
        last_name    = CASE WHEN v_nom    = '-' THEN last_name    ELSE upper(v_nom) END,
        first_name   = CASE WHEN v_prenom = '-' THEN first_name   ELSE v_prenom END,
        email        = CASE WHEN v_email  = '-' THEN email        ELSE v_email END,
        phone_number = CASE WHEN v_tel    = '-' THEN phone_number ELSE NULLIF(v_tel, '') END
       WHERE id = v_user.id;
      v_details := 'Coordonnées modifiées';
    ELSE
      RAISE EXCEPTION 'Action inconnue « % » : reinitialiser, deverrouiller, desactiver, activer ou modifier', v_action;
  END CASE;

  -- Ferme les sessions ouvertes (jetons émis avant ce changement)
  UPDATE users SET token_version = COALESCE(token_version, 0) + 1, updated_at = NOW(), updated_by = 'SYSTEM'
   WHERE id = v_user.id;

  INSERT INTO audit_logs (public_id, username, action, entity_type, entity_id, details, action_date, status,
                          created_at, updated_at, created_by, deleted)
  VALUES (gen_random_uuid()::text, 'SYSTEM', 'AUDITOR_' || upper(v_action), 'USER', v_user.public_id,
          v_details || ' — compte ' || v_login || ' (script docs/scripts/auditeur.sql)', NOW(), 'SUCCESS',
          NOW(), NOW(), 'SYSTEM', false);

  RAISE NOTICE 'Compte auditeur « % » : %', v_login, v_details;
END $$;

COMMIT;
