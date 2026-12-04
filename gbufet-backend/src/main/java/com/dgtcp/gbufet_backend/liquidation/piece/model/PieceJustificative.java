package com.dgtcp.gbufet_backend.liquidation.piece.model;

import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.shared.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Fichier joint à une liquidation comme pièce justificative : un fichier au plus par pièce (contrainte
 * d'unicité liquidation + type).
 *
 * <p>Seules les métadonnées sont en base ; le contenu est dans le stockage de fichiers, sous
 * {@link #cleStockage}. Le nom affiché est nettoyé à l'enregistrement et ne sert jamais à retrouver
 * le fichier.
 */
@Entity
@Table(name = "pieces_justificatives",
        uniqueConstraints = @UniqueConstraint(name = "uk_piece_liquidation_type", columnNames = {"liquidation_id", "type_piece"}),
        indexes = @Index(name = "idx_piece_liquidation", columnList = "liquidation_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PieceJustificative extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "liquidation_id", nullable = false)
    private Liquidation liquidation;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_piece", nullable = false, length = 20)
    private TypePiece typePiece;

    /** Nom d'affichage et de téléchargement, nettoyé ; son extension correspond au format reconnu. */
    @Column(name = "nom_fichier", nullable = false, length = 160)
    private String nomFichier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FormatFichier format;

    /** Taille en octets. */
    @Column(nullable = false)
    private Long taille;

    /** SHA-256 du contenu, en hexadécimal : permet de prouver qu'un fichier n'a pas changé. */
    @Column(name = "empreinte_sha256", nullable = false, length = 64)
    private String empreinteSha256;

    /** Clé opaque du port de stockage ; jamais exposée hors du serveur. */
    @Column(name = "cle_stockage", nullable = false, unique = true, length = 100)
    private String cleStockage;
}
