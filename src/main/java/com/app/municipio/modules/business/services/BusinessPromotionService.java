package com.app.municipio.modules.business.services;

import com.app.municipio.modules.business.dto.Request.CreateBusinessPromoDto;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.BusinessPromo;
import com.app.municipio.modules.business.repositories.BusinessPromoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessPromotionService {

    private final BusinessPromoRepository businessPromoRep;

    public String createBusinessPromo(CreateBusinessPromoDto dto) {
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


}
