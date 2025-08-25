package com.app.municipio.modules.business.dto.Request;

import com.app.municipio.modules.business.models.enums.DeliveryService;
import com.app.municipio.modules.business.models.enums.SalePlace;
import com.app.municipio.modules.business.models.BusinessCategory;
import com.app.municipio.modules.photos.models.Photo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BusinessFullUpdateDto {
    // Información básica
    private String commercialName;
    private String description;
    private String facebook;
    private String instagram;
    private String tiktok;
    private String website;
    private String phone;
    private Boolean acceptsWhatsappOrders;
    private String whatsappNumber;
    private String address;
    private String googleMapsCoordinates;
    private String schedules;

    // Cambios que solo se pueden hacer en RECHAZADO
    private Long categoryId; // Nueva categoría
    private DeliveryService deliveryService;
    private SalePlace salePlace;

    // Fotos: logo y carrusel
    private MultipartFile logoFile; // nuevo logo
    private MultipartFile[] carouselFiles; // nuevas fotos del carrusel
}
