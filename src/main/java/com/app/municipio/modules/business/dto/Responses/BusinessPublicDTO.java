package com.app.municipio.modules.business.dto.Responses;
import com.app.municipio.modules.business.dto.Responses.CategoryBusinessDTO;
import com.app.municipio.modules.business.models.enums.DeliveryService;
import com.app.municipio.modules.business.models.enums.SalePlace;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BusinessPublicDTO {
    private Long id;

    private String commercialName;
    private String description;

    private String phone;
    private String email;
    private String whatsappNumber;

    private String facebook;
    private String instagram;
    private String tiktok;
    private String website;

    private String address;
    private String parishCommunitySector;
    private String googleMapsCoordinates;

    private String logoUrl;
    private List<String> photos;

    private List<String> schedules;

    private Boolean acceptsWhatsappOrders;
    private DeliveryService deliveryService;
    private SalePlace salePlace;

    private CategoryBusinessDTO category;
}
