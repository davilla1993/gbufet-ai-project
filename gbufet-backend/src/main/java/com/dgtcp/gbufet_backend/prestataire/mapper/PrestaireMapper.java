package com.dgtcp.gbufet_backend.prestataire.mapper;
import com.dgtcp.gbufet_backend.prestataire.dto.PrestaireDTO;
import com.dgtcp.gbufet_backend.prestataire.model.Prestataire;
import com.dgtcp.gbufet_backend.prestataire.model.TypePrestataire;

import org.springframework.stereotype.Component;

@Component
public class PrestaireMapper {

    public PrestaireDTO toDto(Prestataire entity) {
        if (entity == null) return null;
        return PrestaireDTO.builder()
                .publicId(entity.getPublicId())
                .typePrestataire(entity.getTypePrestataire())
                .denominationSociale(entity.getDenominationSociale())
                .formeJuridique(entity.getFormeJuridique())
                .identifiantFiscal(entity.getIdentifiantFiscal())
                .nom(entity.getNom())
                .prenom(entity.getPrenom())
                .numeroPiece(entity.getNumeroPiece())
                .specialite(entity.getSpecialite())
                .adresse(entity.getAdresse())
                .telephone(entity.getTelephone())
                .email(entity.getEmail())
                .active(entity.getActive())
                .displayName(entity.getDisplayName())
                .build();
    }

    public Prestataire toEntity(PrestaireDTO dto) {
        if (dto == null) return null;
        Prestataire entity = new Prestataire();
        entity.setTypePrestataire(dto.getTypePrestataire() != null ? dto.getTypePrestataire() : TypePrestataire.ENTREPRISE);
        entity.setDenominationSociale(dto.getDenominationSociale());
        entity.setFormeJuridique(dto.getFormeJuridique());
        entity.setIdentifiantFiscal(dto.getIdentifiantFiscal());
        entity.setNom(dto.getNom());
        entity.setPrenom(dto.getPrenom());
        entity.setNumeroPiece(dto.getNumeroPiece());
        entity.setSpecialite(dto.getSpecialite());
        entity.setAdresse(dto.getAdresse());
        entity.setTelephone(dto.getTelephone());
        entity.setEmail(dto.getEmail());
        entity.setActive(dto.getActive() != null ? dto.getActive() : true);
        return entity;
    }
}


