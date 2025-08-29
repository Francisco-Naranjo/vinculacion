package com.app.municipio.modules.business.services;

import com.app.municipio.application.cloudinary.CloudinaryService;
import com.app.municipio.application.validations.annotation.FileSize;
import com.app.municipio.application.validations.annotation.FileType;
import com.app.municipio.modules.business.dto.Request.CreateBusinessPromoDto;
import com.app.municipio.modules.business.dto.Responses.BusinessPromoDto;
import com.app.municipio.modules.business.models.BusinessPromo;
import com.app.municipio.modules.business.models.enums.PromoType;
import com.app.municipio.modules.business.repositories.BusinessPromoRepository;
import com.app.municipio.modules.business.repositories.BusinessRepository;
import com.app.municipio.modules.photos.enums.PhotoType;
import com.app.municipio.modules.photos.models.Photo;
import com.app.municipio.modules.photos.repository.PhotoRepository;
import io.micrometer.common.lang.Nullable;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Validated
public class BusinessPromotionService {

    private final BusinessPromoRepository businessPromoRep;
    private final CloudinaryService cloudinaryService;
    private final PhotoRepository photoRepository;
    private final BusinessRepository businessRepository;

    @Transactional
    public String createBusinessPromo(
            @Valid CreateBusinessPromoDto dto,
            @FileType({ "jpg", "jpeg", "png" }) @FileSize(max = 2, unit = FileSize.Unit.MB) MultipartFile photo,
            Long userId) {
        if (dto.getFechaPromoFin().isBefore(dto.getFechaPromoInicio())) {
            throw new IllegalArgumentException("Fecha inicio debe ser mayor a la fecha fin");
        }
        var business = businessRepository.findByIdAndUserId(dto.getBusinessId(), userId)
                .orElseThrow(() -> new IllegalArgumentException("Negocio no encontrado o no pertenece al usuario"));

        BusinessPromo businessPromo = BusinessPromo.builder()
                .business(business)
                .tipoPromocion(dto.getTipoPromocion())
                .tituloPromocion(dto.getTituloPromocion())
                .fechaPromoInicio(dto.getFechaPromoInicio())
                .fechaPromoFin(dto.getFechaPromoFin())
                .condiciones(dto.getCondiciones())
                .build();
        // Guardar primero la promoción para evitar TransientObjectException al asociar
        // la foto
        businessPromo = businessPromoRep.save(businessPromo);
        try {
            if (photo != null && !photo.isEmpty()) {
                var uploadData = cloudinaryService.uploadFile(photo, "promociones");
                photoRepository.save(com.app.municipio.modules.photos.models.Photo.builder()
                        .publicId(uploadData.get(1))
                        .url(uploadData.get(0))
                        .fileType(uploadData.get(2))
                        .photoType(PhotoType.PROMOTION)
                        .businessPromo(businessPromo)
                        .business(business)
                        .build());
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Error al subir la foto de la promoción: " + e.getMessage());
        }
        return "Promoción de negocio registrado exitosamente.";
    }

    public List<BusinessPromoDto> listPromXBusinessId(Long id) {

        if (id == null) {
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
                        .businessImageUrl(entity.getPhotos().stream()
                            .findFirst()
                            .map(Photo::getUrl)
                            .orElse(null))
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
                        .businessId(entity.getBusiness() != null ? entity.getBusiness().getId() : null)
                        .businessImageUrl(entity.getPhotos().stream()
                            .findFirst()
                            .map(Photo::getUrl)
                            .orElse(null))
                        .businessName(entity.getBusiness().getCommercialName())
                        .build())
                .toList();
    }

    public List<BusinessPromoDto> searchPromotions(@Nullable PromoType type, @Nullable Long categoryId) {
        List<BusinessPromo> promotions = businessPromoRep.searchPromos(LocalDate.now(), type, categoryId);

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
                        .businessImageUrl(
                                entity.getPhotos() != null && !entity.getPhotos().isEmpty()
                                        ? entity.getPhotos().getFirst().getUrl()
                                        : null)
                        .businessName(entity.getBusiness().getCommercialName())
                        .build())
                .toList();
    }
}
