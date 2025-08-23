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
import com.app.municipio.modules.photos.dto.Response.PhotoDTO;
import com.app.municipio.modules.photos.enums.PhotoType;
import com.app.municipio.modules.photos.models.Photo;
import com.app.municipio.modules.photos.repository.PhotoRepository;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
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
    private final PhotoRepository photoRepository;
    private static final String WHATSAPP_GLOBAL_REGEX = "^\\+[1-9]\\d{7,14}$";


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
                                 @Nullable MultipartFile[] carrouselPhotos) {

        AppUser user = findAuthenticatedUser();
        BusinessCategory category = findCategoryById(dto.getCategoryId());
        List<Photo> photos = new ArrayList<>();
        List<String> dataLogo = null;
        List<List<String>> dataSlides = null;
        String schedulesJoined = validateAndJoinSchedules(dto.getSchedules());

        try {
            if(logoFile != null) dataLogo = uploadOptionalFile(logoFile);
            if(!(carrouselPhotos == null)) dataSlides = uploadMultipleFiles(carrouselPhotos);
            if(!(dto.getWhatsappNumber() != null && !dto.getWhatsappNumber().isEmpty())) {
                if (!validateWhatsapp(dto.getWhatsappNumber())) {
                    throw new ClientException("El número de WhatsApp debe ser un número celular ecuatoriano válido (09XXXXXXXX)", HttpStatus.BAD_REQUEST);
                }
            }

            Business business = Business.builder()
                    .user(user)
                    .category(category)
                    .commercialName(dto.getCommercialName())
                    .phone(dto.getPhone())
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
                    .registrationDate(dto.getRegistrationDate())
                    .address(dto.getAddress())
                    .googleMapsCoordinates(dto.getGoogleMapsCoordinates())
                    .schedules(schedulesJoined)
                    .validationStatus(ValidationStatus.PENDING)
                    .build();
            var businessSaved = businessRepository.save(business);


            if(!(dataLogo == null)) {
                var logo = Photo.builder()
                        .url(dataLogo.get(0))
                        .publicId(dataLogo.get(1))
                        .fileType(dataLogo.get(2))
                        .business(businessSaved)
                        .photoType(PhotoType.LOGO)
                        .build();

                photos.add(logo);

            }

            if(!(dataSlides == null)) {
                for (List<String> slideData : dataSlides) {
                    Photo slide = Photo.builder()
                            .url(slideData.get(0))
                            .publicId(slideData.get(1))
                            .fileType(slideData.get(2))
                            .photoType(PhotoType.SLIDE)
                            .business(businessSaved)
                            .build();
                    photos.add(slide);

                }
            }

            businessSaved.setPhotos(photos);
            businessRepository.save(businessSaved);

            return "Negocio registrado exitosamente.";

        } catch (IOException e) {
            throw new ClientException("Error al subir archivos: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    private BusinessDTO mapToPrivateBusinessDTO(Business business) {
        List<String> schedules = splitToList(business.getSchedules());

        return BusinessDTO.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .phone(business.getPhone())
                .parishCommunitySector(business.getParishCommunitySector())
                .description(business.getDescription())
                .facebook(business.getFacebook())
                .instagram(business.getInstagram())
                .tiktok(business.getTiktok())
                .website(business.getWebsite())
                .deliveryService(business.getDeliveryService())
                .salePlace(business.getSalePlace())
                .acceptsWhatsappOrders(business.getAcceptsWhatsappOrders())
                .receivedUdelSupport(business.getReceivedUdelSupport())
                .udelSupportDetails(business.getUdelSupportDetails())
                .validationStatus(business.getValidationStatus())
                .registrationDate(business.getRegistrationDate())
                // Nuevos campos añadidos
                .address(business.getAddress())
                .googleMapsCoordinates(business.getGoogleMapsCoordinates())
                .schedules(schedules)
                .photos(
                        business.getPhotos().stream()
                                .map(photo -> PhotoDTO.builder()
                                        .id(photo.getId())
                                        .url(photo.getUrl())
                                        .publicId(photo.getPublicId())
                                        .fileType(photo.getFileType())
                                        .photoType(photo.getPhotoType())
                                        .build())
                                .collect(Collectors.toList())
                )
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


    @Transactional(readOnly = true)
    public PagedResponse<BusinessPublicCards> listPublicApproved(@Nullable String categoryName, int page, int size) {
        Page<Business> businesses = (categoryName != null && !categoryName.isBlank())
                ? businessRepository.findAllByCategoryAndValidationStatus(categoryName, ValidationStatus.VALIDATED, PageRequest.of(page, size))
                : businessRepository.findByValidationStatus(ValidationStatus.VALIDATED, PageRequest.of(page, size));
        return new PagedResponse<>(businesses.map(this::mapToPublicBusinessCards));
    }

    private BusinessPublicCards mapToPublicBusinessCards(Business business) {
        var logoUrl = business.getPhotos() != null && !business.getPhotos().isEmpty()
                ? business.getPhotos().stream()
                .filter(photo -> photo.getPhotoType() == PhotoType.LOGO)
                .findFirst()
                .map(Photo::getUrl)
                .orElse(null)
                : null;
        return BusinessPublicCards.builder()
                .id(business.getId())
                .commercialName(business.getCommercialName())
                .description(business.getDescription())
                .address(business.getAddress())
                .phone(business.getPhone())
                .logoUrl(logoUrl)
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
        List<String> schedules = splitToList(b.getSchedules());

        //Campos que podrá ver el usuario
        return BusinessPublicDTO.builder()
                .id(b.getId())
                .commercialName(b.getCommercialName())
                .description(b.getDescription())
                .phone(b.getPhone())
                .whatsappNumber(b.getWhatsappNumber())
                .facebook(b.getFacebook())
                .instagram(b.getInstagram())
                .tiktok(b.getTiktok())
                .website(b.getWebsite())
                .address(b.getAddress())
                .parishCommunitySector(b.getParishCommunitySector())
                .googleMapsCoordinates(b.getGoogleMapsCoordinates())
                .photos(
                        b.getPhotos().stream()
                                .map(photo -> PhotoDTO.builder()
                                        .id(photo.getId())
                                        .url(photo.getUrl())
                                        .fileType(photo.getFileType())
                                        .photoType(photo.getPhotoType())
                                        .build())
                                .collect(Collectors.toList())
                )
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
                .acceptsWhatsappOrders(business.getAcceptsWhatsappOrders())
                .whatsappNumber(business.getWhatsappNumber())
                .address(business.getAddress())
                .googleMapsCoordinates(business.getGoogleMapsCoordinates())
                .schedules(business.getSchedules())
                .build();
    }

    private AppUser findAuthenticatedUser() {
        return appUserRepository.findByUsername(authService.getAuthenticatedUser().getUsername())
                .orElseThrow(() -> new ClientException("User not found", HttpStatus.NOT_FOUND));
    }

    private BusinessCategory findCategoryById(Long categoryId) {
        return businessCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ClientException("Category not found", HttpStatus.NOT_FOUND));
    }

    private List<String> uploadOptionalFile(@Nullable MultipartFile file) throws IOException {
        if (file != null && !file.isEmpty()) {
            return cloudinaryService.uploadFile(file, "business/logos");
        } else {
            throw new ClientException("Logo file cannot be null or empty", HttpStatus.BAD_REQUEST);
        }
    }


    private List<List<String>> uploadMultipleFiles(@Nullable MultipartFile[] files) throws IOException {
        if (files == null) throw new ClientException("Files array cannot be null", HttpStatus.BAD_REQUEST);
        return Arrays.stream(files)
                .filter(f -> f != null && !f.isEmpty())
                .map(f -> {
                    try {
                        return cloudinaryService.uploadFile(f, "business/carrousel");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }).toList();
    }

    private List<String> splitToList(String value) {
        if (value == null || value.isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.asList(value.split("\\+"));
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

    public static boolean validateWhatsapp(String telefono) {
        if (telefono == null || telefono.isEmpty())  throw new ClientException("El número de teléfono no puede ser nulo o vacío", HttpStatus.BAD_REQUEST);
        if (!Pattern.matches(WHATSAPP_GLOBAL_REGEX, telefono)) throw new ClientException("El número de WhatsApp debe estar en formato internacional válido (+XXXXXXXX...)", HttpStatus.BAD_REQUEST);
        return true;
    }


}
