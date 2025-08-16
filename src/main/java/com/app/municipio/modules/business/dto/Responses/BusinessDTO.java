package com.app.municipio.modules.business.dto.Responses;

import com.app.municipio.modules.business.dto.Request.ProductServiceDTO;
import com.app.municipio.modules.business.models.enums.DeliveryService;
import com.app.municipio.modules.business.models.enums.SalePlace;
import com.app.municipio.modules.business.models.enums.ValidationStatus;

import lombok.*;
import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BusinessDTO {
    private Long id;

    private String commercialName;

    private String representativeName;

    private String cedulaOrRuc;

    private String phone;

    private String email;

    private String parishCommunitySector;

    private String facebook;

    private String instagram;

    private String tiktok;

    private String website;

    private String description;

    private Boolean acceptsWhatsappOrders;

    private DeliveryService deliveryService;

    private SalePlace salePlace;

    private Boolean receivedUdelSupport;

    private String udelSupportDetails;

    private String signatureUrl;

    private LocalDate registrationDate;

    private String cedulaFileUrl;

    private String logoUrl;

    private ValidationStatus validationStatus;

    private UserBasicInfoDTO user;

    private CategoryBusinessDTO category;

    // Nuevos campos añadidos
    private String address;

    private String googleMapsCoordinates;

    private List<String> carrouselImagesUrls;

    private List<String> schedules;

    private String productsServices;

    private String rejectionReason;
}

