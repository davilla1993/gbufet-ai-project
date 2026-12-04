package com.dgtcp.gbufet_backend.shared.util;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.iam.model.Permission;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.nomenclature.model.Nomenclature;
import com.dgtcp.gbufet_backend.organisation.model.Direction;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;

public class ErrorMessages {


    // Authentification
    public static final String TOKEN_MISSING = "Authentification requise. Veuillez vous connecter avec vos identifiants.";
    public static final String TOKEN_INVALID = "Votre session a expiré. Veuillez vous reconnecter.";
    public static final String TOKEN_EXPIRED = "Votre session a expiré. Veuillez vous reconnecter.";
    public static final String CREDENTIALS_INVALID = "Nom d'utilisateur ou mot de passe incorrect.";

    // Changement de profil actif
    public static final String PROFILE_UNAVAILABLE = "Ce profil n'est pas disponible pour votre compte.";
    public static final String PROFILE_ALREADY_ACTIVE = "Ce profil est déjà votre profil actif.";
    public static final String ACCOUNT_DISABLED = "Votre compte est désactivé. Contactez l'administrateur.";
    public static final String ACCOUNT_LOCKED = "Compte temporairement verrouillé après plusieurs tentatives incorrectes. Réessayez dans quelques minutes ou contactez l'administrateur.";
    public static final String ACCOUNT_NOT_LOCKED = "Ce compte n'est pas verrouillé.";
    public static final String TEMPORARY_PASSWORD_EXPIRED = "Votre mot de passe provisoire a expiré. Veuillez contacter l'administrateur pour obtenir un nouveau mot de passe.";
    public static final String OWN_ACCOUNT_MODIFICATION = "Vous ne pouvez pas modifier le rôle, l'état ni le mot de passe de votre propre compte depuis cet écran : un autre administrateur doit le faire.";
    public static final String USER_EMAIL_NOT_MODIFIABLE = "L'adresse email d'un compte ne se modifie pas une fois le compte créé.";
    public static final String ADMIN_ROLE_NOT_COMBINABLE = "Le rôle Administrateur ne peut pas être cumulé avec un autre rôle.";
    public static final String ADMIN_ROLE_BUSINESS_PERMISSION = "Le rôle Administrateur est limité à la gestion des comptes : la permission « %s » ne peut pas lui être attribuée.";
    public static final String IAM_PERMISSION_ADMIN_ONLY = "La permission « %s » est réservée au rôle Administrateur : elle ne peut pas être attribuée au rôle %s.";
    public static final String AUDIT_PERMISSION_NOT_ASSIGNABLE = "La permission « %s » est réservée à l'auditeur : elle ne s'attribue pas depuis l'application.";
    public static final String SEPARATION_OF_DUTIES = "Séparation des tâches : la permission « %s » (rôle %s) ne peut pas être cumulée avec la permission « %s » (rôle %s).";
    public static final String AUDITOR_ACCOUNT_PROTECTED = "Le compte de l'auditeur ne se modifie pas depuis l'application : l'auditeur contrôle les actions de l'administration. S'adresser à l'équipe en charge de la base de données.";
    public static final String AUDITOR_ROLE_NOT_ASSIGNABLE = "Le rôle Auditeur ne s'attribue pas depuis l'application : les comptes auditeur sont créés dans la base de données.";
    public static final String AUDITOR_ROLE_PROTECTED = "Le rôle Auditeur ne se modifie pas depuis l'application (permissions et état).";
    public static final String ROLE_INACTIVE = "Le rôle %s est désactivé : il ne peut pas être attribué.";
    public static final String ADMIN_ROLE_NOT_DEACTIVABLE = "Le rôle Administrateur ne peut pas être désactivé : plus personne ne pourrait gérer les comptes.";
    public static final String ADMIN_PERMISSION_REQUIRED = "La permission « %s » ne peut pas être retirée du rôle Administrateur : elle est indispensable à la gestion des comptes et des rôles.";
    public static final String TEMP_PASSWORD_EMAIL_FAILED = "Le mot de passe provisoire n'a pas pu être envoyé par email : rien n'a été enregistré. Vérifiez l'adresse de l'agent ou réessayez ; si le problème persiste, contactez le support.";
    public static final String LOGIN_RATE_LIMITED ="Trop de tentatives de connexion. Veuillez patienter quelques minutes avant de réessayer.";
    public static final String SESSION_ALREADY_ACTIVE = "Une session est déjà active sur un autre appareil. Voulez-vous vous déconnecter des autres sessions pour continuer ?";

    // Autorisation
    public static final String ACCESS_DENIED = "Vous n'avez pas la permission d'accéder à cette ressource.";
    public static final String ADMIN_REQUIRED = "Seuls les administrateurs peuvent accéder à cette ressource.";
    public static final String ROLE_REQUIRED = "Vous n'avez pas le rôle requis pour effectuer cette action.";

    // Ressources
    public static final String RESOURCE_NOT_FOUND = "La ressource demandée n'existe pas.";
    public static final String RESOURCE_SUPPRIMEE = "Ce dossier n'existe plus : il a été supprimé entre-temps.";
    public static final String USER_NOT_FOUND = "Utilisateur introuvable.";
    public static final String ROLE_NOT_FOUND = "Rôle introuvable.";


    // Conflits
    public static final String USERNAME_ALREADY_EXISTS = "Ce nom d'utilisateur est déjà utilisé. Veuillez en choisir un autre.";
    public static final String EMAIL_ALREADY_EXISTS = "Cet email est déjà utilisé. Veuillez en choisir un autre.";
    public static final String RESOURCE_ALREADY_EXISTS = "Cette ressource existe déjà.";
    public static final String DUPLICATE_ENTRY = "Cette entrée existe déjà.";

    // Validation
    public static final String INVALID_INPUT = "Les données fournies sont invalides.";
    public static final String REQUEST_MALFORMED = "La requête est mal formée.";
    public static final String METHOD_NOT_ALLOWED = "Cette opération n'est pas autorisée sur cette ressource.";
    public static final String UNSUPPORTED_MEDIA_TYPE = "Le format de la requête n'est pas pris en charge.";
    public static final String VALIDATION_FAILED = "Erreur de validation des données.";
    public static final String PASSWORD_INVALID = "Le mot de passe doit contenir de 8 à 25 caractères, dont une majuscule, une minuscule, un chiffre et un caractère spécial.";
    public static final String PASSWORD_MISMATCH = "Les mots de passe ne correspondent pas.";
    public static final String CURRENT_PASSWORD_INCORRECT = "Le mot de passe actuel est incorrect.";
    public static final String PASSWORD_ATTEMPTS_EXCEEDED = "Trop de mots de passe actuels incorrects. Réessayez dans quelques minutes ou contactez l'administrateur.";
    public static final String PASSWORD_REUSED = "Le nouveau mot de passe doit être différent de l'actuel.";
    public static final String PASSWORD_ALREADY_SET = "Votre mot de passe est déjà défini. Pour le modifier, utilisez « Changer mon mot de passe ».";
    public static final String OTP_ACCOUNT_LOCKED = "Compte temporairement verrouillé après plusieurs codes incorrects. Réessayez dans quelques minutes ou contactez l'administrateur.";
    public static final String OTP_CODE_INCORRECT = "Code incorrect. Il vous reste %d essai(s).";
    public static final String OTP_CODE_EXPIRED = "Le code a expiré. Veuillez en demander un nouveau.";
    public static final String OTP_TOO_MANY_ATTEMPTS = "Trop d'essais incorrects. Veuillez vous reconnecter.";
    public static final String OTP_SESSION_EXPIRED = "Session expirée. Veuillez vous reconnecter.";
    public static final String OTP_RESEND_LIMIT = "Nombre maximal de renvois atteint. Veuillez vous reconnecter.";
    public static final String OTP_EMAIL_FAILED = "Le code de connexion n'a pas pu être envoyé par email. Réessayez dans quelques instants ; si le problème persiste, contactez l'administrateur.";
    public static final String OTP_RESEND_TOO_SOON = "Veuillez patienter quelques instants avant de demander un nouveau code.";
    public static final String PASSWORD_CHANGE_REQUIRED = "Vous devez définir votre mot de passe avant de poursuivre.";
    public static final String EMPTY_FIELD = "Ce champ est obligatoire.";
    public static final String FIELD_MIN_3_CHARS = "Le champ doit contenir au moins 3 caractères.";
    public static final String USERNAME_TOO_LONG = "L'identifiant ne doit pas dépasser 20 caractères.";
    public static final String FIELD_TOO_LONG = "Le champ est trop long.";
    public static final String ADDITIONAL_ROLES_TOO_MANY = "Un compte ne peut avoir qu'un seul rôle additionnel.";
    public static final String DIRECTION_INACTIVE = "La direction %s est désactivée : elle ne peut pas être attribuée.";
    public static final String POSTE_INACTIVE = "Le poste %s est désactivé : il ne peut pas être attribué.";
    public static final String PHONE_INVALID = "Le numéro de téléphone doit être à 8 chiffres, avec ou sans le préfixe +228. Ex: 90010203 ou +228 90010203";
    public static final String MATRICULE_REQUIRED = "Le matricule est obligatoire.";
    public static final String PHONE_INTL_INVALID = "Numéro invalide. Togo : 8 chiffres, avec ou sans +228 (ex: 90 01 02 03). Étranger : + indicatif pays puis le numéro (ex: +33 6 12 34 56 78).";
    public static final String EMAIL_INVALID ="L'adresse email est invalide.";
    public static final String EMAIL_DOMAIN_INVALID = "L'adresse email doit être une adresse du Trésor public (…@tresorpublic.gouv.tg).";
    public static final String JUSTIFICATION_MIN_10_CHARS = "La justification doit contenir au moins 10 caractères.";
    public static final String MONTANT_REQUIRED = "Le montant est obligatoire.";
    public static final String QUANTITE_REQUIRED = "La quantité est obligatoire.";
    public static final String PRIX_UNITAIRE_REQUIRED = "Le prix unitaire est obligatoire.";

    // Opérations
    public static final String LOT_ELEMENT_EN_ECHEC = "%s : %s Aucun élément de la sélection n'a été traité.";
    public static final String USER_USERNAME_EXISTS = "Cet identifiant est déjà utilisé par un autre compte.";
    public static final String USER_EMAIL_EXISTS = "Cette adresse email est déjà utilisée par un autre compte.";
    public static final String USER_MATRICULE_EXISTS = "Ce matricule est déjà utilisé par un autre compte.";
    public static final String DONNEE_EN_CONFLIT = "L'opération n'a pas pu être enregistrée car elle entre en conflit avec des données existantes. Veuillez actualiser la page et réessayer.";
    public static final String DONNEE_EN_COURS_DE_TRAITEMENT = "Cette donnée est en cours de traitement par un autre utilisateur. Veuillez réessayer dans quelques instants.";
    public static final String OPERATION_FAILED = "L'opération n'a pas pu être complétée. Veuillez réessayer.";
    public static final String DELETE_FAILED = "La suppression a échoué. Vérifiez que la ressource existe.";
    public static final String UPDATE_FAILED = "La mise à jour a échoué. Vérifiez les données fournies.";
    public static final String CREATE_FAILED = "La création a échoué. Vérifiez les données fournies.";
    public static final String OPERATION_TYPE_REQUIRED = "Le type d'opération est obligatoire.";
    public static final String SOLDE_INSUFFISANT = "Solde insuffisant dans le compte Fonds d'Équipement (Actuel : %s, Demandé : %s).";

    // Métier — général
    public static final String USER_INACTIVE = "Ce compte est inactif.";
    public static final String INSUFFICIENT_PERMISSIONS = "Vous n'avez pas les permissions nécessaires pour cette action.";
    public static final String ACTION_NOT_ALLOWED = "Cette action n'est pas autorisée.";
    public static final String MONTANT_ENTIER_REQUIS = "Le montant doit être un nombre entier de FCFA, sans décimales.";
    public static final String MONTANT_MUST_BE_POSITIVE = "Le montant doit être positif.";
    public static final String MONTANT_DEPASSE_CAPACITE = "Le calcul dépasse la capacité du système : opération refusée, aucun solde n'a été modifié.";
    public static final String LIBELLE_TOO_LONG = "Le libellé ne doit pas dépasser 300 caractères.";
    public static final String REFERENCE_TOO_LONG = "La référence ne doit pas dépasser 100 caractères.";
    public static final String BENEFICIAIRE_TOO_LONG = "Le bénéficiaire ne doit pas dépasser 300 caractères.";
    public static final String PIECE_TOO_LONG = "Un numéro de pièce ne doit pas dépasser 255 caractères.";
    public static final String OBSERVATION_TOO_LONG = "L'observation ne doit pas dépasser 2000 caractères.";
    public static final String MOTIF_TOO_LONG = "Le motif ne doit pas dépasser %d caractères.";
    public static final String LOT_TROP_GRAND = "Une sélection ne peut pas dépasser %d éléments à la fois. Réduisez la sélection puis recommencez.";
    public static final String LIBELLE_REQUIRED = "Le libellé est obligatoire.";

    // Métier — Exercice budgétaire
    public static final String EXERCICE_NOT_FOUND = "Exercice introuvable.";
    public static final String EXERCICE_ANNEE_ALREADY_EXISTS = "Un exercice budgétaire pour l'année %d existe déjà.";
    public static final String EXERCICE_STATUT_NON_MODIFIABLE = "Le statut d'un exercice ne se modifie pas : un exercice est clos uniquement par l'action « Clôturer l'exercice », après ses visas, et cette clôture est définitive.";
    public static final String EXERCICE_DEJA_CLOS = "L'exercice %d a déjà été clos par une autre opération. Actualisez la page et recommencez.";
    public static final String EXERCICE_ANNEE_TRIMESTRES_EXISTANTS = "L'année de l'exercice ne peut plus être modifiée : des trimestres existent pour l'exercice %d.";
    public static final String EXERCICE_REFERENCE_SOI_MEME = "Un exercice ne peut pas être sa propre référence.";

    // Métier — Direction
    public static final String DIRECTION_CODE_CHANGE_FORBIDDEN = "Impossible de modifier le code de la direction \"%s\" : elle est déjà utilisée dans le système.";
    public static final String DIRECTION_DELETE_USED_IN_LIGNES = "Impossible de supprimer la direction \"%s\" : elle est utilisée dans des lignes budgétaires.";
    public static final String DIRECTION_DELETE_USED_IN_USERS = "Impossible de supprimer la direction \"%s\" : des utilisateurs y sont rattachés.";

    // Métier — Nomenclature
    public static final String NO_ACTIVE_VERSION = "Aucune version de nomenclature active.";
    public static final String VERSION_NOT_FOUND = "Version de nomenclature introuvable.";
    public static final String VERSION_SOURCE_NOT_FOUND = "Version source introuvable.";
    public static final String VERSION_PUBLIC_ID_REQUIRED = "Le code de la version est obligatoire.";
    public static final String VERSION_CODE_ALREADY_EXISTS = "Une version avec le code '%s' existe déjà.";
    public static final String VERSION_ARCHIVED_NOT_EDITABLE = "Impossible d'ajouter un élément à une version archivée.";
    public static final String VERSION_ARCHIVED_NOT_ACTIVATABLE = "Impossible d'activer une version archivée.";
    public static final String VERSION_ALREADY_ACTIVE = "Cette version est déjà active.";
    public static final String VERSION_NOT_BROUILLON = "Impossible de %s un élément d'une version %s. Créez une nouvelle version BROUILLON.";
    public static final String NOMENCLATURE_IN_USE = "Cet élément de nomenclature (%s) est déjà utilisé dans des lignes budgétaires et ne peut plus être modifié.";
    public static final String VERSION_EMPTY_NOT_ACTIVATABLE = "Impossible d'activer une version sans élément de nomenclature.";
    public static final String NOMENCLATURE_PARENT_OTHER_VERSION = "Le parent doit appartenir à la même version de nomenclature.";
    public static final String NOMENCLATURE_PARENT_CYCLE = "Un élément ne peut pas être son propre parent ni celui d'un de ses ascendants.";
    public static final String NOMENCLATURE_NIVEAU_MISMATCH = "Le niveau %d ne correspond pas au parent : niveau attendu %d.";
    public static final String NOMENCLATURE_NIVEAU_MAX = "La nomenclature ne compte que 3 niveaux (article, paragraphe, ligne).";
    public static final String NOMENCLATURE_HAS_CHILDREN = "L'élément de nomenclature (%s) a des éléments enfants : supprimez-les ou modifiez-les d'abord.";

    // Métier — Ligne budgétaire
    public static final String LIGNE_NOMENCLATURE_VERSION_INACTIVE = "L'élément de nomenclature (%s) n'appartient pas à la version active.";
    public static final String LIGNE_NOMENCLATURE_NIVEAU = "L'élément de nomenclature (%s) n'est pas une ligne (niveau 3) : une ligne budgétaire s'impute sur une ligne de nomenclature.";
    public static final String STATUT_NOT_FOUND = "Statut '%s' introuvable.";
    public static final String STATUT_C1_NOT_FOUND = "Statut initial de liquidation (C1) introuvable.";
    public static final String LIGNE_NOT_DRAFT = "Seules les lignes en brouillon (D0) ou saisies (D1) peuvent être supprimées.";

    // Métier — Liquidation
    public static final String LIGNE_NOT_ADOPTED = "Seules les lignes budgétaires adoptées (D4A) peuvent faire l'objet d'une liquidation.";
    public static final String LIQUIDATION_NOT_DRAFT_UPDATE = "Seules les liquidations au statut Brouillon (C1) peuvent être modifiées.";
    public static final String LIQUIDATION_NOT_DRAFT_DELETE = "Seules les liquidations au statut Brouillon (C1) peuvent être supprimées.";

    // Pièces justificatives
    public static final String PIECE_TYPE_OBLIGATOIRE = "Indiquez la pièce à laquelle le fichier se rattache.";
    public static final String PIECE_NUMERO_AVANT_FICHIER = "Renseignez le numéro de la pièce « %s » avant d'en joindre le fichier.";
    public static final String PIECE_NUMERO_FICHIER_JOINT = "La pièce « %s » a un fichier joint : son numéro ne peut pas être vide. Retirez d'abord le fichier.";
    public static final String PIECE_FICHIER_VIDE = "Le fichier est vide ou absent.";
    public static final String PIECE_TROP_VOLUMINEUSE = "Fichier trop volumineux : %s au plus.";
    public static final String PIECE_FORMAT_REFUSE = "Format refusé : seuls les fichiers PDF, JPEG et PNG sont acceptés.";
    public static final String PIECES_LIQUIDATION_NON_BROUILLON = "Les pièces justificatives ne se modifient que tant que la liquidation est en brouillon (C1).";
    public static final String ENVOI_TROP_VOLUMINEUX = "Fichier trop volumineux.";
    public static final String ENVOI_INCOMPLET = "Envoi incomplet : le fichier n'a pas été reçu.";
    public static final String STATUT_TRANSITION_FORBIDDEN = "Changement de statut non autorisé de %s vers %s.";
    public static final String STATUT_TRANSITION_NOT_ALLOWED_FOR_USER = "Vous n'êtes pas habilité à effectuer le passage de %s vers %s.";
    public static final String PROPRE_DOSSIER_INTERDIT = "Vous ne pouvez ni valider ni approuver %s, que vous avez vous-même créé(e).";
    public static final String MOTIF_REJET_REQUIRED = "Le motif de rejet est obligatoire.";
    public static final String DIRECTION_SCOPE_DENIED = "Cette ressource appartient à une autre direction.";
    public static final String LIQUIDATION_TYPE_REQUIRED = "Le type de liquidation est obligatoire.";
    public static final String PRESTATAIRE_REQUIRED = "Le prestataire est obligatoire pour une prestation externe.";
    public static final String OBJET_REQUIRED = "L'objet est obligatoire pour une prestation externe.";
    public static final String OBJET_MIN_3 = "L'objet doit contenir au moins 3 caractères.";
    public static final String OBJET_TOO_LONG = "L'objet ne doit pas dépasser 150 caractères.";
    public static final String PRESTATAIRE_NOT_FOUND = "Prestataire introuvable.";
    public static final String PRESTATAIRE_INACTIVE = "Ce prestataire est désactivé : il ne peut pas être choisi pour cette liquidation.";
    public static final String PRESTATAIRE_DEJA_SUPPRIME = "Ce prestataire est déjà supprimé.";
    public static final String PRESTATAIRE_SUPPRESSION_DOSSIER_SOUMIS = "Ce prestataire est utilisé dans un dossier de liquidation soumis : il ne peut pas être supprimé. Désactivez-le pour qu'il ne soit plus proposé sur les nouveaux dossiers.";
    public static final String PRESTATAIRE_SUPPRESSION_BROUILLON = "Ce prestataire est porté par un brouillon de liquidation : il ne peut pas être supprimé. Désactivez-le, ou retirez-le du brouillon.";
    public static final String PRESTATAIRE_IDENTITE_VERROUILLEE = "Ce prestataire est utilisé dans un dossier de liquidation soumis : son identité (type, dénomination, nom, prénom, identifiant fiscal, pièce) n'est plus modifiable. Seuls l'adresse, le téléphone, l'email et l'état actif peuvent être changés.";
    public static final String PRESTATAIRE_IFU_EXISTANT = "Un prestataire avec cet identifiant fiscal existe déjà.";
    public static final String PRESTATAIRE_IFU_SUPPRIME = "Un prestataire supprimé porte déjà cet identifiant fiscal.";
    public static final String BENEFICIAIRE_REQUIRED = "Le bénéficiaire est obligatoire pour une dépense interne.";
    public static final String MONTANT_INSUFFISANT = "Crédits insuffisants. Disponible : %s FCFA, Demandé : %s FCFA.";
    public static final String MONTANT_INSUFFISANT_APPROBATION = "Impossible d'approuver : Crédits insuffisants (Disponible : %s FCFA).";
    public static final String LIGNE_MONTANT_NUL = "La ligne %s a un montant nul ou négatif : elle ne peut pas poursuivre le circuit de validation.";
    public static final String LIGNE_NOT_EDITABLE = "Seules les lignes en brouillon (D0) ou saisies (D1) peuvent être modifiées.";
    public static final String LIGNE_SAISIE_RESERVEE = "Une ligne déjà saisie (D1) ne peut plus être modifiée ni supprimée par une direction : elle relève désormais du CDFM.";
    public static final String QUANTITE_PRIX_NEGATIFS = "La quantité et le prix unitaire ne peuvent pas être négatifs.";
    public static final String QUANTITE_PRIX_INVALIDES = "La quantité ou le prix unitaire n'est pas un nombre valide.";
    public static final String LIGNE_MONTANT_TROP_ELEVE = "Le montant (quantité × prix unitaire) est trop élevé : vérifiez la quantité et le prix unitaire saisis.";
    public static final String LIGNE_TRIMESTRE_REQUIS = "Rattachez la ligne à au moins un trimestre.";
    public static final String LIGNE_NON_REJETEE = "Seule une ligne rejetée peut être corrigée.";
    public static final String LIGNE_DEJA_CORRIGEE = "Cette ligne rejetée a déjà été corrigée : une ligne rejetée ne se corrige qu'une fois.";
    public static final String LIGNE_CORRECTION_NON_SUPPRIMABLE = "Une ligne de correction ne peut pas être supprimée : la correction d'un rejet reste tracée.";
    public static final String LIGNE_CORRECTION_RATTACHEMENT = "Une ligne de correction ne peut changer ni de direction ni d'exercice.";
    public static final String QUANTITES_VIREMENT_INVALIDES = "Les nouvelles quantités doivent être des nombres positifs ou nuls.";
    public static final String BENEFICIAIRE_MIN_3 = "Le bénéficiaire doit contenir au moins 3 caractères.";
    public static final String MOTIF_REFUS_DEPASSEMENT = "Dépassement refusé par le TGE : %s";
    public static final String SOLDE_INSUFFISANT_DEBIT = "Solde insuffisant (%s FCFA) pour valider le débit de %s FCFA.";
    public static final String CREDIT_MANQUANT_LIQUIDATION = "Dépassement de crédit bloqué : Il vous manque %s FCFA pour valider cette liquidation. Veuillez demander un aménagement budgétaire à l'Ordonnateur Délégué.";
    public static final String DEBIT_SUPERIEUR_SOLDE = "Le débit (%s FCFA) dépasse le solde disponible du compte (%s FCFA).";
    public static final String REJET_INDIVIDUEL = "Le rejet doit être individuel : une seule opération à la fois.";
    public static final String DENOMINATION_REQUIRED = "La dénomination sociale (au moins 3 caractères) est obligatoire pour une entreprise.";
    public static final String NOM_PRENOM_REQUIRED = "Le nom et le prénom (au moins 3 caractères chacun) sont obligatoires pour un prestataire individuel.";
    // Métier — Aménagements budgétaires
    public static final String VIREMENT_MEME_LIGNE = "Un virement de crédit ne peut pas se faire au sein d'une même ligne (même compte, même direction, même activité) : utilisez la réaffectation trimestrielle.";
    public static final String REAFFECTATION_LIGNES_DIFFERENTES = "Une réaffectation trimestrielle se fait au sein d'une même ligne (même compte, même direction, même activité) : utilisez le virement de crédit.";
    public static final String REAFFECTATION_MEMES_TRIMESTRES = "La réaffectation doit se faire entre des trimestres différents.";
    // Clôtures à plusieurs visas
    public static final String CLOTURE_DOSSIERS_EN_COURS = "Clôture impossible : des dossiers sont encore en cours sur %s (%s). Terminez-les ou rejetez-les.";
    public static final String VISA_DOSSIERS_EN_COURS = "Visa impossible : des dossiers sont encore en cours sur %s (%s). Terminez-les ou rejetez-les.";
    public static final String CLOTURE_VISA_BUDGET_MANQUANT = "Clôture impossible : le visa du Chef Division Finances et Matériel manque pour %s.";
    public static final String CLOTURE_VISA_COMPTE_MANQUANT = "Clôture impossible : le visa du Trésorier Général de l'État manque pour %s.";
    public static final String CLOTURE_TRIMESTRE_OUVERT = "Clôture impossible : le trimestre %s est encore ouvert. Clôturez-le d'abord.";
    public static final String CLOTURE_AUTEUR_VISA = "Clôture impossible : vous avez posé un visa pour %s. Celui qui vise ne clôture pas.";
    public static final String TRIMESTRE_SANS_NUMERO = "Le trimestre « %s » n'a pas de numéro : ses dossiers en cours ne peuvent pas être comptés.";
    public static final String VISA_DEJA_POSE = "Ce visa est déjà posé.";
    public static final String VISA_INTROUVABLE = "Aucun visa à retirer.";
    public static final String VISA_RETRAIT_AUTEUR = "Seul l'auteur d'un visa peut le retirer.";
    public static final String VISA_TRIMESTRE_NON_OUVERT = "Seul un trimestre ouvert peut être visé pour clôture.";
    public static final String VISA_EXERCICE_NON_OUVERT = "Seul un exercice ouvert peut être visé pour clôture.";
    public static final String VISA_NATURE_TRIMESTRE = "La clôture d'un trimestre ne demande que le visa « budget ».";
    public static final String EXERCICE_ENCORE_OUVERT = "L'exercice %d est encore ouvert : clôturez-le avant de créer le suivant.";
    public static final String EXERCICE_ANNEE_NON_POSTERIEURE = "L'année du nouvel exercice (%d) doit être postérieure à celle du dernier exercice (%d).";
    public static final String VIREMENT_TRIMESTRE_CLOTURE = "Virement impossible : le trimestre %s de la ligne à créditer est clôturé.";
    public static final String TRIMESTRE_OUVERTURE_PRECEDENT_NON_CLOS = "Ouverture impossible : le trimestre %s doit d'abord être ouvert puis clôturé. Les trimestres s'ouvrent dans l'ordre.";
    public static final String LIQUIDATION_TRIMESTRE_CLOTURE = "La liquidation est impossible : le trimestre %s est clôturé.";
    public static final String LIQUIDATION_TRIMESTRE_NON_OUVERT = "La liquidation est impossible : le trimestre %s n'est pas encore ouvert par l'Ordonnateur Délégué.";
    public static final String REAFFECTATION_TRIMESTRE_CLOTURE = "Réaffectation impossible : le trimestre %s est clôturé, on ne peut plus le créditer.";
    public static final String LIGNE_TRIMESTRE_CLOTURE = "Le trimestre %s est clôturé : une ligne ne peut plus lui être rattachée.";
    // Métier — Trimestre
    public static final String TRIMESTRE_NOT_FOUND = "Trimestre introuvable.";
    public static final String TRIMESTRE_CLOSED = "Le trimestre %s est actuellement fermé.";
    public static final String TRIMESTRE_INVALID = "Le trimestre sélectionné est invalide ou ne correspond pas à l'exercice.";
    public static final String TRIMESTRE_CLOTURE_SUIVANT_CLOS = "Clôture impossible : le trimestre suivant (%s) est déjà clôturé.";
    public static final String TRIMESTRE_REPORT_ERREUR = "Erreur lors du report automatique à la clôture : aucune modification n'a été enregistrée.";
    public static final String TRIMESTRE_REPORT_DESTINATION_MODIFIEE = "La ligne de destination du report a été modifiée entre-temps : relancez la clôture.";
    // Métier — Exercice clos et dates
    public static final String EXERCICE_CLOS = "L'exercice %d est clos : cette action n'est plus possible (saisie ou modification d'une ligne, aménagement, passage à l'étape suivante d'un dossier). Seul le rejet d'un dossier en cours reste autorisé.";
    public static final String SAISIE_ETAT_REQUIS = "Précisez si la saisie doit être ouverte ou fermée.";
    public static final String NOM_ACTIVITE_TOO_LONG = "Le nom de l'activité ne doit pas dépasser 255 caractères.";
    public static final String LIBELLE_EXERCICE_TOO_LONG = "Le libellé de l'exercice ne doit pas dépasser 100 caractères.";
    public static final String DATE_REQUIRED = "La date est obligatoire.";

    // Erreurs système
    public static final String INTERNAL_SERVER_ERROR = "Une erreur système est survenue. Veuillez réessayer plus tard.";
    public static final String SERVICE_UNAVAILABLE = "Le service est temporairement indisponible. Veuillez réessayer plus tard.";
}


