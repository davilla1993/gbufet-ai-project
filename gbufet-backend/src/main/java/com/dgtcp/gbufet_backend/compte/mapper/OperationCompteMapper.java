package com.dgtcp.gbufet_backend.compte.mapper;
import com.dgtcp.gbufet_backend.compte.dto.OperationCompteDTO;
import com.dgtcp.gbufet_backend.compte.model.OperationCompte;
import com.dgtcp.gbufet_backend.compte.model.TypeOperation;

import org.springframework.stereotype.Component;

@Component
public class OperationCompteMapper {

    public OperationCompteDTO toDto(OperationCompte entity) {
        if (entity == null) return null;
        return OperationCompteDTO.builder()
                .publicId(entity.getPublicId())
                .compteReservePublicId(entity.getCompteReserve().getPublicId())
                .typeOperation(entity.getTypeOperation())
                .montant(entity.getMontant())
                .libelle(entity.getLibelle())
                .reference(entity.getReference())
                .dateOperation(entity.getDateOperation())
                .soldeAvant(entity.getSoldeAvant())
                .soldeApres(entity.getSoldeApres())
                .statutCode(entity.getStatutCode())
                .motifRejet(entity.getMotifRejet())
                .depassementAutorise(entity.isDepassementAutorise())
                .build();
    }
}


