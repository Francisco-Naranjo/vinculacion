package com.app.municipio.modules.business.services;


import com.app.municipio.application.cloudinary.CloudinaryService;
import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.application.utils.PagedResponse;
import com.app.municipio.modules.business.dto.Request.CreateNewBusinessDTO;
import com.app.municipio.modules.business.dto.Request.ProductServiceDTO;
import com.app.municipio.modules.business.dto.Responses.BusinessDTO;
import com.app.municipio.modules.business.dto.Responses.CategoryBusinessDTO;
import com.app.municipio.modules.business.dto.Responses.UserBasicInfoDTO;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.BusinessCategory;
import com.app.municipio.modules.business.models.ProductService;
import com.app.municipio.modules.business.models.enums.DeliveryService;
import com.app.municipio.modules.business.models.enums.SalePlace;
import com.app.municipio.modules.business.models.enums.ValidationStatus;
import com.app.municipio.modules.business.repositories.BusinessCategoryRepository;
import com.app.municipio.modules.business.repositories.BusinessRepository;
import com.app.municipio.modules.business.repositories.ProductServiceRepository;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.models.enums.UserRoles;
import com.app.municipio.modules.users.repositories.UsersRepository;
import com.app.municipio.modules.users.services.AuthService;
import io.micrometer.common.lang.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final UsersRepository appUserRepository;
    private final BusinessCategoryRepository businessCategoryRepository;
    private final CloudinaryService cloudinaryService;
    private final ProductServiceRepository productServiceRepository;
    private final AuthService authService;

    public PagedResponse<BusinessDTO> listPrivateBusinesses(@Nullable String categoryName, Pageable pageable) {
        AppUser user = appUserRepository.findByUsername(authService.getAuthenticatedUser().getUsername())
                .orElseThrow(() -> new ClientException("User not found", HttpStatus.NOT_FOUND));

        Page<Business> businesses;

        if(user.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equalsIgnoreCase("ROLE_" + UserRoles.USER.name()))
        ){
            businesses = (categoryName != null)
                    ? businessRepository.findAllByCategoryAndUserId(categoryName, user.getId(), pageable)
                    : businessRepository.findAllByUserId(user.getId(), pageable);
        }else{
            businesses = (categoryName != null)
                    ? businessRepository.findAllByCategory(categoryName, pageable)
                    : businessRepository.findAll(pageable);
        }

        Page<BusinessDTO> dtoPage = businesses.map(this::mapToPrivateBusinessDTO);
        return new PagedResponse<>(dtoPage);
    }

    public PagedResponse<BusinessDTO> listPublicBusinesses(@Nullable String categoryName, Pageable pageable){
        Page<Business> businesses = (categoryName != null)
                ? businessRepository.findAllByCategory(categoryName, pageable)
                : businessRepository.findAll(pageable);

        Page<BusinessDTO> dtoPage = businesses.map(this::mapToPublicBusinessDTO);
        return new PagedResponse<>(dtoPage);
    }

    public String createBusiness(CreateNewBusinessDTO dto,
                                 @Nullable MultipartFile logoFile,
                                 @Nullable MultipartFile signatureFile,
                                 MultipartFile cedulaFile,
                                 @Nullable MultipartFile[] carrouselPhotos) {

        AppUser user = appUserRepository.findByUsername(authService.getAuthenticatedUser().getUsername())
                .orElseThrow(() -> new ClientException("User not found", HttpStatus.NOT_FOUND));

        BusinessCategory category = businessCategoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ClientException("Category not found", HttpStatus.NOT_FOUND));

        StringBuilder joinedCarrouselPhotos = new StringBuilder();
        StringBuilder joinedSchedules = new StringBuilder();

        try {
            String signatureUrl = (signatureFile != null)
                    ? cloudinaryService.uploadFile(signatureFile, "business/signatures").getFirst()
                    : null;

            String logoUrl = (logoFile != null)
                    ? cloudinaryService.uploadFile(logoFile, "business/logos").getFirst()
                    : null;

            if(carrouselPhotos != null) {
                for (MultipartFile photo : carrouselPhotos) {
                    if (photo != null && !photo.isEmpty()) {
                        String photoUrl = cloudinaryService.uploadFile(photo, "business/carrousel").getFirst();
                        if (!joinedCarrouselPhotos.isEmpty()) {
                            joinedCarrouselPhotos.append("+");
                        }
                        joinedCarrouselPhotos.append(photoUrl);
                    }
                }
            }

            for(String schedule : dto.getSchedules()) {
                if (schedule == null || schedule.isEmpty()) throw new ClientException("Schedule cannot be null or empty", HttpStatus.BAD_REQUEST);
                if (schedule.length() > 50) throw new ClientException("Schedule exceeds maximum length of 50 characters", HttpStatus.BAD_REQUEST);
                if (!joinedSchedules.isEmpty()) joinedSchedules.append("+");
                joinedSchedules.append(schedule);
            }

            String cedulaFileUrl = cloudinaryService.uploadFile(cedulaFile, "business/ids").getFirst();

            Business business = Business.builder()
                    .user(user)
                    .category(category)
                    .commercialName(dto.getCommercialName())
                    .representativeName(dto.getRepresentativeName())
                    .phone(dto.getPhone())
                    .email(dto.getEmail())
                    .parishCommunitySector(dto.getParishCommunitySector())
                    .facebook(dto.getFacebook())
                    .instagram(dto.getInstagram())
                    .tiktok(dto.getTiktok())
                    .website(dto.getWebsite())
                    .description(dto.getDescription())
                    .acceptsWhatsappOrders(dto.getAcceptsWhatsappOrders())
                    .whatsappNumber(dto.getWhatsappNumber())
                    .deliveryService(DeliveryService.valueOf(dto.getDeliveryService().toUpperCase()))
                    .salePlace(SalePlace.valueOf(dto.getSalePlace().toUpperCase()))
                    .receivedUdelSupport(dto.getReceivedUdelSupport())
                    .udelSupportDetails(dto.getUdelSupportDetails())
                    .signatureUrl(signatureUrl)
                    .cedulaFileUrl(cedulaFileUrl)
                    .logoUrl(logoUrl)
                    .registrationDate(dto.getRegistrationDate())
                    .address(dto.getAddress())
                    .GoogleMapsCoordinates(dto.getGoogleMapsCoordinates())
                    .carrouselImagesUrls(String.valueOf(joinedCarrouselPhotos))
                    .schedules(String.valueOf(joinedSchedules))
                    .validationStatus(ValidationStatus.PENDING)
                    .productsServices(new ArrayList<>())
                    .build();


            List<ProductService> productList = new ArrayList<>();
            if (dto.getProductsServices() != null && !dto.getProductsServices().isEmpty()) {
                for (int i = 0; i < dto.getProductsServices().size(); i++) {
                    ProductServiceDTO productDto = dto.getProductsServices().get(i);

                    ProductService product = ProductService.builder()
                            .name(productDto.getName())
                            .description(productDto.getDescription())
                            .business(business)
                            .build();

                    productList.add(product);
                }
            }else throw new ClientException("Products services are empty", HttpStatus.BAD_REQUEST);

            businessRepository.save(business);

            if (!productList.isEmpty()) {
                productServiceRepository.saveAll(productList);
            }

            return "Negocio registrado exitosamente.";

        } catch (IOException e) {
            throw new ClientException("Error al subir archivos: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }


    private BusinessDTO mapToPrivateBusinessDTO(Business business) {
        List<String> carrouselImagesUrls = splitToList(business.getCarrouselImagesUrls());
        List<String> schedules = splitToList(business.getSchedules());

        return BusinessDTO.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .representativeName(business.getRepresentativeName())
                .email(business.getEmail())
                .phone(business.getPhone())
                .parishCommunitySector(business.getParishCommunitySector())
                .description(business.getDescription())
                .logoUrl(business.getLogoUrl())
                .facebook(business.getFacebook())
                .instagram(business.getInstagram())
                .tiktok(business.getTiktok())
                .website(business.getWebsite())
                .deliveryService(business.getDeliveryService())
                .salePlace(business.getSalePlace())
                .acceptsWhatsappOrders(business.getAcceptsWhatsappOrders())
                .receivedUdelSupport(business.getReceivedUdelSupport())
                .signatureUrl(business.getSignatureUrl())
                .cedulaFileUrl(business.getCedulaFileUrl())
                .udelSupportDetails(business.getUdelSupportDetails())
                .validationStatus(business.getValidationStatus())
                .registrationDate(business.getRegistrationDate())
                // Nuevos campos añadidos
                .address(business.getAddress())
                .googleMapsCoordinates(business.getGoogleMapsCoordinates())
                .carrouselImagesUrls(carrouselImagesUrls)
                .schedules(schedules)
                // Relacionados
                .user(UserBasicInfoDTO.builder()
                        .id(business.getUser().getId())
                        .name(business.getUser().getName())
                        .email(business.getUser().getEmail())
                        .identification(business.getUser().getIdentification())
                        .build())
                .category(CategoryBusinessDTO.builder()
                        .id(business.getCategory().getId())
                        .name(business.getCategory().getName())
                        .build())
                .build();
    }



    private BusinessDTO mapToPublicBusinessDTO(Business business) {

        List<String> carrouselImagesUrls = splitToList(business.getCarrouselImagesUrls());
        List<String> schedules = splitToList(business.getSchedules());

        return BusinessDTO.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .representativeName(business.getRepresentativeName())
                .email(business.getEmail())
                .phone(business.getPhone())
                .parishCommunitySector(business.getParishCommunitySector())
                .description(business.getDescription())
                .logoUrl(business.getLogoUrl())
                .facebook(business.getFacebook())
                .instagram(business.getInstagram())
                .tiktok(business.getTiktok())
                .website(business.getWebsite())
                .deliveryService(business.getDeliveryService())
                .salePlace(business.getSalePlace())
                .acceptsWhatsappOrders(business.getAcceptsWhatsappOrders())
                .validationStatus(business.getValidationStatus())
                // Nuevos campos añadidos
                .address(business.getAddress())
                .googleMapsCoordinates(business.getGoogleMapsCoordinates())
                .carrouselImagesUrls(carrouselImagesUrls)
                .schedules(schedules)
                // Relacionados
                .user(UserBasicInfoDTO.builder()
                        .id(business.getUser().getId())
                        .name(business.getUser().getName())
                        .email(business.getUser().getEmail())
                        .identification(business.getUser().getIdentification())
                        .build())
                .category(CategoryBusinessDTO.builder()
                        .id(business.getCategory().getId())
                        .name(business.getCategory().getName())
                        .build())
                .build();
    }

    private List<String> splitToList(String value) {
        if (value == null || value.isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.asList(value.split("\\+"));
    }

}
