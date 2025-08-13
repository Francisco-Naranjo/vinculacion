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
                                 MultipartFile signatureFile,
                                 MultipartFile cedulaFile,
                                 @Nullable MultipartFile[] productPhotos) {

        AppUser user = appUserRepository.findByUsername(authService.getAuthenticatedUser().getUsername())
                .orElseThrow(() -> new ClientException("User not found", HttpStatus.NOT_FOUND));

        BusinessCategory category = businessCategoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ClientException("Category not found", HttpStatus.NOT_FOUND));

        try {
            String signatureUrl = cloudinaryService.uploadFile(signatureFile, "business/signatures").getFirst();

            String logoUrl = (logoFile != null)
                    ? cloudinaryService.uploadFile(logoFile, "business/logos").getFirst()
                    : null;

            String cedulaFileUrl = cloudinaryService.uploadFile(cedulaFile, "business/ids").getFirst();

            Business business = Business.builder()
                    .user(user)
                    .category(category)
                    .commercialName(dto.getCommercialName())
                    .representativeName(dto.getRepresentativeName())
                    .cedulaOrRuc(dto.getIdentificationNumber())
                    .phone(dto.getPhone())
                    .email(dto.getEmail())
                    .parishCommunitySector(dto.getParishCommunitySector())
                    .facebook(dto.getFacebook())
                    .instagram(dto.getInstagram())
                    .tiktok(dto.getTiktok())
                    .website(dto.getWebsite())
                    .description(dto.getDescription())
                    .acceptsWhatsappOrders(dto.getAcceptsWhatsappOrders())
                    .deliveryService(DeliveryService.valueOf(dto.getDeliveryService().toUpperCase()))
                    .salePlace(SalePlace.valueOf(dto.getSalePlace().toUpperCase()))
                    .receivedUdelSupport(dto.getReceivedUdelSupport())
                    .udelSupportDetails(dto.getUdelSupportDetails())
                    .signatureUrl(signatureUrl)
                    .cedulaFileUrl(cedulaFileUrl)
                    .logoUrl(logoUrl)
                    .registrationDate(dto.getRegistrationDate())
                    .validationStatus(ValidationStatus.PENDING)
                    .productsServices(new ArrayList<>())
                    .build();


            List<ProductService> productList = new ArrayList<>();
            if (dto.getProductsServices() != null && !dto.getProductsServices().isEmpty()) {
                for (int i = 0; i < dto.getProductsServices().size(); i++) {
                    ProductServiceDTO productDto = dto.getProductsServices().get(i);

                    String photoUrl = null;
                    if (productPhotos != null && i < productPhotos.length && productPhotos[i] != null) {
                        photoUrl = cloudinaryService.uploadFile(productPhotos[i], "business/products").getFirst();
                    }

                    ProductService product = ProductService.builder()
                            .name(productDto.getName())
                            .description(productDto.getDescription())
                            .price(productDto.getPrice())
                            .photoUrl(photoUrl)
                            .business(business)
                            .build();

                    productList.add(product);
                }
            }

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
        return BusinessDTO.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .representativeName(business.getRepresentativeName())
                .cedulaOrRuc(business.getCedulaOrRuc())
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
        return BusinessDTO.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .representativeName(business.getRepresentativeName())
                .cedulaOrRuc(business.getCedulaOrRuc())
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





}
