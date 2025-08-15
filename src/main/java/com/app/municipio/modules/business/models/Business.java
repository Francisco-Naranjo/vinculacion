package com.app.municipio.modules.business.models;

import com.app.municipio.modules.business.models.enums.DeliveryService;
import com.app.municipio.modules.business.models.enums.SalePlace;
import com.app.municipio.modules.business.models.enums.ValidationStatus;
import com.app.municipio.modules.users.models.AppUser;
import io.github.luidmidev.jakarta.validations.EquatorCi;
import io.github.luidmidev.jakarta.validations.PhoneNumber;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Builder
@Table(name = "business")
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_business")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne
    @JoinColumn(name = "category_business_id", nullable = false)
    private BusinessCategory category;

    @Column(name = "commercial_name", nullable = false, length = 50)
    private String commercialName;

    @Column(name = "representative_name", nullable = false, length = 30)
    private String representativeName;


    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "parish_community_sector", nullable = false, length = 100)
    private String parishCommunitySector;

    // Social Media URLs
    @Column(name = "facebook_url")
    private String facebook;

    @Column(name = "instagram_url")
    private String instagram;

    @Column(name = "tiktok_url")
    private String tiktok;

    @Column(name = "website_url")
    private String website;

    // Contact Information
    @PhoneNumber
    @Column(name = "contact_phone", nullable = false)
    private String phone;

    @Email
    @Column(name = "email_address", nullable = false)
    private String email;

    @Column(name = "accepts_whatsapp_orders", nullable = false)
    private Boolean acceptsWhatsappOrders;

    // WhatsApp Number
    @PhoneNumber
    @Column(name = "whatsapp_number")
    private String whatsappNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_service", nullable = false)
    private DeliveryService deliveryService;

    @Enumerated(EnumType.STRING)
    @Column(name = "sales_place", nullable = false)
    private SalePlace salePlace;

    @Column(name = "udel_support_received", nullable = false)
    private Boolean receivedUdelSupport;

    @Column(name = "udel_support_details", columnDefinition = "TEXT", length = 100)
    private String udelSupportDetails;

    @Column(name = "signature_url")
    private String signatureUrl;

    @Column(name = "registration_date", nullable = false)
    private LocalDate registrationDate;

    @Column(name = "identification_file_url", nullable = false)
    private String cedulaFileUrl;

    @Column(name = "logo_url")
    private String logoUrl;

    @OneToMany(mappedBy = "business", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductService> productsServices = new ArrayList<>();

    @Column(name = "carrusel_images_urls", columnDefinition = "TEXT")
    private String carrouselImagesUrls;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "google_maps_coordinates")
    private String GoogleMapsCoordinates;

    @Column(name = "schedules", columnDefinition = "TEXT", nullable = false)
    private String schedules;

    @Enumerated(EnumType.STRING)
    @Column(name = "validation_status", nullable = false)
    private ValidationStatus validationStatus;

}