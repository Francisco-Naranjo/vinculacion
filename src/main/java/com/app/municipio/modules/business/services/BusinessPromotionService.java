package com.app.municipio.modules.business.services;

import com.app.municipio.modules.business.dto.Request.CreateBusinessPromoDto;
import com.app.municipio.modules.business.dto.Responses.BusinessPromoDto;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.BusinessPromo;
import com.app.municipio.modules.business.models.enums.PromoType;
import com.app.municipio.modules.business.repositories.BusinessPromoRepository;
import io.micrometer.common.lang.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BusinessPromotionService {

    private final BusinessPromoRepository businessPromoRep;

    public String createBusinessPromo(CreateBusinessPromoDto dto) {
        if (dto.getFechaPromoFin().isBefore(dto.getFechaPromoInicio())) {
            throw new IllegalArgumentException("Fecha inicio debe ser mayor a la fecha fin");
        }

        BusinessPromo businessPromo = BusinessPromo.builder()
                .business(Business.builder().id(dto.getBusinessId()).build())
                .tipoPromocion(dto.getTipoPromocion())
                .tituloPromocion(dto.getTituloPromocion())
                .fechaPromoInicio(dto.getFechaPromoInicio())
                .fechaPromoFin(dto.getFechaPromoFin())
                .condiciones(dto.getCondiciones())
                .build();
        var businessPromoSaved = businessPromoRep.save(businessPromo);

        businessPromoRep.save(businessPromoSaved);

        return "Promoción de negocio registrado exitosamente.";
    }

    public List<BusinessPromoDto> listPromXBusinessId( Long id) {

        if (id == null ) {
            throw new IllegalArgumentException("Por favor enviar el negocio");
        }
        List<BusinessPromo> promotions = businessPromoRep.findAllActivePromosByBusinessId(LocalDate.now(), id);
        return promotions
                .stream()
                .map(entity -> BusinessPromoDto.builder()
                        .idBusinessPromo(entity.getId())
                        .fechaPromoInicio(entity.getFechaPromoInicio())
                        .fechaPromoFin(entity.getFechaPromoFin())
                        .condiciones(entity.getCondiciones())
                        .tituloPromocion(entity.getTituloPromocion())
                        .tipoPromocion(entity.getTipoPromocion())
                        .businessId(entity.getBusiness().getId())
                        .businessName(entity.getBusiness().getCommercialName())
                        .build())
                .toList();
    }

    public List<BusinessPromoDto> listPublicBusinessesProms(@Nullable PromoType type) {
        List<BusinessPromo> promotions;
        if (type == null) {
            promotions = businessPromoRep.findAllActivePromosPublic(LocalDate.now());
        } else {
            promotions = businessPromoRep.findAllActivePromosPublicFiltered(LocalDate.now(), type);
        }
        return promotions
                .stream()
                .map(entity -> BusinessPromoDto.builder()
                        .idBusinessPromo(entity.getId())
                        .fechaPromoInicio(entity.getFechaPromoInicio())
                        .fechaPromoFin(entity.getFechaPromoFin())
                        .condiciones(entity.getCondiciones())
                        .tituloPromocion(entity.getTituloPromocion())
                        .tipoPromocion(entity.getTipoPromocion())
                        .businessId(entity.getBusiness().getId())
                        .businessName(entity.getBusiness().getCommercialName())
                        .build())
                .toList();
    }
}
