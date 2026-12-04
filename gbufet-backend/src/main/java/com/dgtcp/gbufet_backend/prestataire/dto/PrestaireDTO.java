package com.dgtcp.gbufet_backend.prestataire.dto;

import com.dgtcp.gbufet_backend.prestataire.model.TypePrestataire;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PrestaireDTO {

    /**
     * Togo : 8 chiffres, préfixe +228 facultatif (90 01 02 03, +228 90010203).
     * Étranger : + puis 8 à 15 chiffres indicatif compris (format E.164, indicatif ≠ 228)
     * (+33 6 12 34 56 78, +1-555-123-4567). Séparateurs admis : espace, point, tiret.
     * Même règle côté frontend (prestataires.ts).
     */
    public static final String PHONE_REGEX =
            "^(?:(?:\\+228[\\s.-]?)?\\d{2}(?:[\\s.-]?\\d{2}){3}|\\+(?!228)[1-9](?:[\\s.-]?\\d){7,14})$";

    private String publicId;

    @NotNull(message = ErrorMessages.EMPTY_FIELD)
    private TypePrestataire typePrestataire;

    // Entreprise — obligatoire selon le type : contrôlé dans PrestaireService
    // (le formulaire envoie "" pour les champs du type non retenu).
    @Size(max = 200, message = ErrorMessages.FIELD_TOO_LONG)
    private String denominationSociale;
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)
    private String formeJuridique;
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)
    private String identifiantFiscal;

    // Individuel — idem
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)
    private String nom;
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)
    private String prenom;
    @Size(max = 100, message = ErrorMessages.FIELD_TOO_LONG)
    private String numeroPiece;
    @Size(max = 200, message = ErrorMessages.FIELD_TOO_LONG)
    private String specialite;

    // Commun
    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = 300, message = ErrorMessages.FIELD_TOO_LONG)
    private String adresse;

    @NotBlank(message = ErrorMessages.EMPTY_FIELD)
    @Size(max = 50, message = ErrorMessages.FIELD_TOO_LONG)
    @Pattern(regexp = PHONE_REGEX, message = ErrorMessages.PHONE_INTL_INVALID)
    private String telephone;

    // Facultatif (comme dans le formulaire), mais valide s'il est renseigné
    @Size(max = 255, message = ErrorMessages.FIELD_TOO_LONG)
    @Email(message = ErrorMessages.EMAIL_INVALID)
    private String email;

    /** Absent = actif (le serveur le remplace par true). */
    private Boolean active;

    /** En lecture seule : le prestataire porte un dossier soumis, son identité n'est plus modifiable. */
    private Boolean identiteVerrouillee;

    // Nom d'affichage calculé (retourné par le backend)
    private String displayName;
}