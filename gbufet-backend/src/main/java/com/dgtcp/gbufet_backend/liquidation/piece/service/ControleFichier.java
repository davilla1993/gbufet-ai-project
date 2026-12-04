package com.dgtcp.gbufet_backend.liquidation.piece.service;

import com.dgtcp.gbufet_backend.liquidation.piece.model.FormatFichier;
import com.dgtcp.gbufet_backend.shared.exception.BusinessException;
import com.dgtcp.gbufet_backend.shared.stockage.StockageException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;

/**
 * Contrôle d'un fichier reçu, avant tout enregistrement : présence, taille, format reconnu à son
 * contenu, et nom d'affichage nettoyé. Rien de ce que le navigateur annonce (nom, type) n'est cru.
 */
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(PiecesProperties.class)
public class ControleFichier {

    /** Longueur maximale du nom, extension non comprise. */
    private static final int LONGUEUR_NOM_MAX = 120;
    private static final String NOM_PAR_DEFAUT = "piece";

    private final PiecesProperties proprietes;

    /** Fichier accepté : son format réel et le nom sous lequel il sera affiché et téléchargé. */
    public record FichierAccepte(FormatFichier format, String nom) {
    }

    public FichierAccepte controler(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new BusinessException(ErrorMessages.PIECE_FICHIER_VIDE);
        }
        if (fichier.getSize() > proprietes.tailleMax().toBytes()) {
            throw new BusinessException(String.format(ErrorMessages.PIECE_TROP_VOLUMINEUSE, tailleLisible()));
        }
        FormatFichier format = FormatFichier.reconnaitre(entete(fichier))
                .orElseThrow(() -> new BusinessException(ErrorMessages.PIECE_FORMAT_REFUSE));
        return new FichierAccepte(format, nomAffichable(fichier.getOriginalFilename(), format));
    }

    public String tailleLisible() {
        return (proprietes.tailleMax().toBytes() / (1024 * 1024)) + " Mo";
    }

    private static byte[] entete(MultipartFile fichier) {
        try (InputStream in = fichier.getInputStream()) {
            return in.readNBytes(FormatFichier.TAILLE_SIGNATURE_MAX);
        } catch (IOException e) {
            throw new StockageException("Lecture du fichier reçu impossible", e);
        }
    }

    /**
     * Nom nettoyé : dernier segment seulement (pas de chemin), caractères de contrôle et réservés
     * retirés, longueur bornée, extension remplacée par celle du format reconnu.
     */
    static String nomAffichable(String nomOriginal, FormatFichier format) {
        String nom = nomOriginal == null ? "" : nomOriginal;
        nom = nom.substring(Math.max(nom.lastIndexOf('/'), nom.lastIndexOf('\\')) + 1);
        nom = Normalizer.normalize(nom, Normalizer.Form.NFC)
                .replaceAll("[\\p{Cntrl}<>:\"/\\\\|?*]", "")
                .replaceAll("\\s+", " ")
                .trim();
        int point = nom.lastIndexOf('.');
        if (point > 0) {
            nom = nom.substring(0, point);
        }
        nom = nom.replaceAll("^[.\\s]+|[.\\s]+$", "");
        if (nom.isEmpty()) {
            nom = NOM_PAR_DEFAUT;
        }
        if (nom.length() > LONGUEUR_NOM_MAX) {
            nom = nom.substring(0, LONGUEUR_NOM_MAX).trim();
        }
        return nom + "." + format.getExtension();
    }
}
