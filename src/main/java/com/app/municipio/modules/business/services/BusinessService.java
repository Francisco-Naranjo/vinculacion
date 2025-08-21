package com.app.municipio.modules.business.services;


import com.app.municipio.application.cloudinary.CloudinaryService;
import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.application.utils.PagedResponse;
import com.app.municipio.modules.business.dto.Request.CreateNewBusinessDTO;
import com.app.municipio.modules.business.dto.Responses.*;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.BusinessCategory;
import com.app.municipio.modules.business.models.enums.DeliveryService;
import com.app.municipio.modules.business.models.enums.SalePlace;
import com.app.municipio.modules.business.models.enums.ValidationStatus;
import com.app.municipio.modules.business.repositories.BusinessCategoryRepository;
import com.app.municipio.modules.business.repositories.BusinessRepository;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.models.enums.UserRoles;
import com.app.municipio.modules.users.repositories.UsersRepository;
import com.app.municipio.modules.users.services.AuthService;
import io.micrometer.common.lang.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final UsersRepository appUserRepository;
    private final BusinessCategoryRepository businessCategoryRepository;
    private final CloudinaryService cloudinaryService;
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

    public String createBusiness(CreateNewBusinessDTO dto,
                                 @Nullable MultipartFile logoFile,
                                 @Nullable MultipartFile signatureFile,
                                 @Nullable MultipartFile[] carrouselPhotos) {

        AppUser user = findAuthenticatedUser();
        BusinessCategory category = findCategoryById(dto.getCategoryId());

        try {
            String signatureUrl = uploadOptionalFile(signatureFile, "business/signatures");
            String logoUrl = uploadOptionalFile(logoFile, "business/logos");
            String carrouselUrls = uploadMultipleFiles(carrouselPhotos);
            String schedulesJoined = validateAndJoinSchedules(dto.getSchedules());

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
                    .logoUrl(logoUrl)
                    .registrationDate(dto.getRegistrationDate())
                    .address(dto.getAddress())
                    .googleMapsCoordinates(dto.getGoogleMapsCoordinates())
                    .carrouselImagesUrls(carrouselUrls)
                    .schedules(schedulesJoined)
                    .validationStatus(ValidationStatus.PENDING)
                    .productsServices(dto.getProductsServices())
                    .build();

            businessRepository.save(business);
            return "Negocio registrado exitosamente.";

        } catch (IOException e) {
            throw new ClientException("Error al subir archivos: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    private AppUser findAuthenticatedUser() {
        return appUserRepository.findByUsername(authService.getAuthenticatedUser().getUsername())
                .orElseThrow(() -> new ClientException("User not found", HttpStatus.NOT_FOUND));
    }

    private BusinessCategory findCategoryById(Long categoryId) {
        return businessCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ClientException("Category not found", HttpStatus.NOT_FOUND));
    }

    private String uploadOptionalFile(@Nullable MultipartFile file, String folder) throws IOException {
        return (file != null && !file.isEmpty())
                ? cloudinaryService.uploadFile(file, folder).getFirst()
                : null;
    }


    private String uploadMultipleFiles(@Nullable MultipartFile[] files) throws IOException {
        if (files == null) return "";
        return Arrays.stream(files)
                .filter(f -> f != null && !f.isEmpty())
                .map(f -> {
                    try {
                        return cloudinaryService.uploadFile(f, "business/carrousel").getFirst();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .collect(Collectors.joining("+"));
    }

    private String validateAndJoinSchedules(List<String> schedules) {
        if (schedules == null) {
            throw new ClientException("Schedules list cannot be null", HttpStatus.BAD_REQUEST);
        }
        return schedules.stream()
                .peek(s -> {
                    if (s == null || s.isEmpty())
                        throw new ClientException("Schedule cannot be null or empty", HttpStatus.BAD_REQUEST);
                    if (s.length() > 50)
                        throw new ClientException("Schedule exceeds maximum length of 50 characters", HttpStatus.BAD_REQUEST);
                })
                .collect(Collectors.joining("+"));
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
                .udelSupportDetails(business.getUdelSupportDetails())
                .validationStatus(business.getValidationStatus())
                .registrationDate(business.getRegistrationDate())
                // Nuevos campos añadidos
                .address(business.getAddress())
                .googleMapsCoordinates(business.getGoogleMapsCoordinates())
                .carrouselImagesUrls(carrouselImagesUrls)
                .schedules(schedules)
                .productsServices(business.getProductsServices())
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
                .productsServices(business.getProductsServices())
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


    @Transactional(readOnly = true)
    public PagedResponse<BusinessPublicCards> listPublicApproved(@Nullable String categoryName, int page, int size) {
        Page<Business> businesses = (categoryName != null && !categoryName.isBlank())
                ? businessRepository.findAllByCategoryAndValidationStatus(categoryName, ValidationStatus.VALIDATED, PageRequest.of(page, size))
                : businessRepository.findByValidationStatus(ValidationStatus.VALIDATED, PageRequest.of(page, size));
        return new PagedResponse<>(businesses.map(this::mapToPublicBusinessCards));
    }

    private BusinessPublicCards mapToPublicBusinessCards(Business business) {
        return BusinessPublicCards.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .description(business.getDescription())
                .address(business.getAddress())
                .phone(business.getPhone())
                .logoUrl(business.getLogoUrl())
                .build();
    }

    public BusinessPublicDTO getPublicBusinessDetails(Long businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ClientException("Business not found", HttpStatus.NOT_FOUND));

        if (business.getValidationStatus() != ValidationStatus.VALIDATED) {
            throw new ClientException("Business is not approved for public view", HttpStatus.FORBIDDEN);
        }

        return mapToPublicBusinessView(business);
    }

    private BusinessPublicDTO mapToPublicBusinessView(Business b) {
        List<String> photos = splitToList(b.getCarrouselImagesUrls());
        List<String> schedules = splitToList(b.getSchedules());

        //Campos que podrá ver el usuario
        return BusinessPublicDTO.builder()
                .id(b.getId())
                .commercialName(b.getCommercialName())
                .description(b.getDescription())
                .phone(b.getPhone())
                .email(b.getEmail())
                .whatsappNumber(b.getWhatsappNumber())
                .facebook(b.getFacebook())
                .instagram(b.getInstagram())
                .tiktok(b.getTiktok())
                .website(b.getWebsite())
                .address(b.getAddress())
                .parishCommunitySector(b.getParishCommunitySector())
                .googleMapsCoordinates(b.getGoogleMapsCoordinates())
                .logoUrl(b.getLogoUrl())
                .photos(photos)
                .schedules(schedules)
                .acceptsWhatsappOrders(b.getAcceptsWhatsappOrders())
                .deliveryService(b.getDeliveryService())
                .salePlace(b.getSalePlace())
                .category(CategoryBusinessDTO.builder()
                        .id(b.getCategory().getId())
                        .name(b.getCategory().getName())
                        .build())
                .build();
    }
 /**
     * Actualiza un negocio existente y retorna BusinessUpdateDto
     */
    public BusinessUpdateDto updateBusiness(Long businessId, BusinessUpdateDto updateDto) {
        // Obtener el usuario autenticado
        AppUser currentUser = appUserRepository.findByUsername(authService.getAuthenticatedUser().getUsername())
                .orElseThrow(() -> new ClientException("Usuario no encontrado", HttpStatus.NOT_FOUND));

        // Buscar el negocio
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ClientException("Negocio no encontrado", HttpStatus.NOT_FOUND));

        // Verificar que el usuario es el propietario del negocio
        if (!business.getUser().getId().equals(currentUser.getId())) {
            throw new ClientException("No tienes permisos para actualizar este negocio", HttpStatus.FORBIDDEN);
        }

        // Actualizar solo los campos permitidos
        updateBusinessFields(business, updateDto);

        // Guardar los cambios
        Business updatedBusiness = businessRepository.save(business);
        
        // Retornar el DTO de actualización con los datos actualizados
        return mapToBusinessUpdateDto(updatedBusiness);
    }

    /**
     * Método para actualizar los campos del negocio
     */
    private void updateBusinessFields(Business business, BusinessUpdateDto updateDto) {
        if (updateDto.getCommercialName() != null) {
            business.setCommercialName(updateDto.getCommercialName());
        }
        
        if (updateDto.getDescription() != null) {
            business.setDescription(updateDto.getDescription());
        }
        
        // Redes sociales
        if (updateDto.getFacebook() != null) {
            business.setFacebook(updateDto.getFacebook());
        }
        
        if (updateDto.getInstagram() != null) {
            business.setInstagram(updateDto.getInstagram());
        }
        
        if (updateDto.getTiktok() != null) {
            business.setTiktok(updateDto.getTiktok());
        }
        
        if (updateDto.getWebsite() != null) {
            business.setWebsite(updateDto.getWebsite());
        }
        
        // Información de contacto
        if (updateDto.getPhone() != null) {
            business.setPhone(updateDto.getPhone());
        }
        
        if (updateDto.getEmail() != null) {
            business.setEmail(updateDto.getEmail());
        }
        
        if (updateDto.getAcceptsWhatsappOrders() != null) {
            business.setAcceptsWhatsappOrders(updateDto.getAcceptsWhatsappOrders());
            
            // Si acepta pedidos por WhatsApp, validar que tenga número
            if (updateDto.getAcceptsWhatsappOrders() && 
                (updateDto.getWhatsappNumber() == null || updateDto.getWhatsappNumber().isBlank())) {
                throw new ClientException("Se requiere número de WhatsApp cuando se aceptan pedidos por WhatsApp", HttpStatus.BAD_REQUEST);
            }
        }
        
        if (updateDto.getWhatsappNumber() != null) {
            business.setWhatsappNumber(updateDto.getWhatsappNumber());
        }
        
        // Ubicación
        if (updateDto.getAddress() != null) {
            business.setAddress(updateDto.getAddress());
        }
        
        if (updateDto.getGoogleMapsCoordinates() != null) {
            business.setGoogleMapsCoordinates(updateDto.getGoogleMapsCoordinates());
        }
        
        // Horarios
        if (updateDto.getSchedules() != null) {
            business.setSchedules(updateDto.getSchedules());
        }
    }

    /**
     * Método auxiliar para mapear Business a BusinessUpdateDto
     */
    private BusinessUpdateDto mapToBusinessUpdateDto(Business business) {
        return BusinessUpdateDto.builder()
                .commercialName(business.getCommercialName())
                .description(business.getDescription())
                .facebook(business.getFacebook())
                .instagram(business.getInstagram())
                .tiktok(business.getTiktok())
                .website(business.getWebsite())
                .phone(business.getPhone())
                .email(business.getEmail())
                .acceptsWhatsappOrders(business.getAcceptsWhatsappOrders())
                .whatsappNumber(business.getWhatsappNumber())
                .address(business.getAddress())
                .googleMapsCoordinates(business.getGoogleMapsCoordinates())
                .schedules(business.getSchedules())
                .build();
    }
}
