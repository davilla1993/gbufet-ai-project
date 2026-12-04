package com.dgtcp.gbufet_backend.liquidation.mapper;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.liquidation.dto.LiquidationDTO;
import com.dgtcp.gbufet_backend.liquidation.model.Liquidation;
import com.dgtcp.gbufet_backend.liquidation.model.TypeLiquidation;

import com.dgtcp.gbufet_backend.shared.util.CalculMontants;
import org.springframework.stereotype.Component;

@Component
public class LiquidationMapper {

    public LiquidationDTO toDto(Liquidation entity) {
        if (entity == null) return null;
        LigneBudgetaire l = entity.getLigneBudgetaire();
        long totalExec = l.getMontantExecute() != null ? l.getMontantExecute() : 0L;
        return LiquidationDTO.builder()
                .publicId(entity.getPublicId())
                .reference(entity.getReference())
                .lignePublicId(l.getPublicId())
                .ligneCode(l.getNomenclature().getCode())
                .ligneLibelle(l.getNomenclature().getLibelle())
                .directionCode(l.getDirection().getCode())
                .statutCode(entity.getStatut() != null ? entity.getStatut().getCode() : null)
                .statutLibelle(entity.getStatut() != null ? entity.getStatut().getLibelle() : null)
                .motifRejet(entity.getMotifRejet())
                .typeLiquidation(entity.getTypeLiquidation())
                .montant(entity.getMontant())
                .prestairePublicId(entity.getPrestataire() != null ? entity.getPrestataire().getPublicId() : null)
                .prestaireNom(entity.getPrestataire() != null ? entity.getPrestataire().getDisplayName() : null)
                .beneficiaire(entity.getBeneficiaire())
                .objet(entity.getObjet())
                .numeroBonCommande(entity.getNumeroBonCommande())
                .numeroBonLivraison(entity.getNumeroBonLivraison())
                .numeroFacture(entity.getNumeroFacture())
                .autrePiece(entity.getAutrePiece())
                .trimestre(entity.getTrimestre())
                .dateLiquidation(entity.getDateLiquidation())
                .observation(entity.getObservation())
                .disponibleApres(CalculMontants.retirer(l.getMontantPrevisionnel(), totalExec))
                .build();
    }

    private long sum(Long... vals) {
        long s = 0;
        for (Long v : vals) if (v != null) s += v;
        return s;
    }
}


