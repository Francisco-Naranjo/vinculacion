package com.app.municipio.modules.business.services;

import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.application.utils.PagedResponse;
import com.app.municipio.modules.business.dto.BusinessPending;
import com.app.municipio.modules.business.dto.Request.BusinessApprovalRequest;
import com.app.municipio.modules.business.dto.Responses.BusinessDTO;
import com.app.municipio.modules.business.dto.Responses.CategoryBusinessDTO;
import com.app.municipio.modules.business.dto.Responses.UserBasicInfoDTO;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.enums.ValidationStatus;
import com.app.municipio.modules.business.repositories.BusinessRepository;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.utils.EmailMessages;
import com.app.municipio.utils.EmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityNotFoundException;

import java.util.List;

@Log4j2
@Service
@Transactional
@RequiredArgsConstructor
public class AdminBusinessService {

    private final BusinessRepository businessRepository;
    private final EmailService emailService;

    /**
     * Lista los negocios pendientes de aprobación
     */
    public PagedResponse<BusinessPending> getPendingBusinesses(int page, int size) {
        var businessesPage = businessRepository.findByValidationStatus(ValidationStatus.PENDING, PageRequest.of(page, size));
        return new PagedResponse<>(businessesPage.map(business -> {
            var ownerName = business.getUser().getName();
            var businessName = business.getCommercialName();
            var status = business.getValidationStatus();

            return BusinessPending.builder()
                    .ownerName(ownerName)
                    .businessPendingBuilders(List.of(
                            BusinessPending.BusinessByOwner.builder()
                                    .id(business.getId())
                                    .businessName(businessName)
                                    .status(status)
                                    .build()
                    ))
                    .build();
        }));
    }


    /**
     * Aprobar o rechazar un negocio
     */
    public void processBusinessApproval(BusinessApprovalRequest request) {
        Business business = businessRepository.findById(request.businessId())
                .orElseThrow(() -> new EntityNotFoundException("Negocio no encontrado"));

        if (business.getValidationStatus() != ValidationStatus.PENDING) {
            throw new ClientException("Solo se pueden procesar negocios pendientes", HttpStatus.BAD_REQUEST);
        }

        AppUser user = business.getUser();

        if (request.approve()) {
            business.setValidationStatus(ValidationStatus.VALIDATED); // aprobado
            business.setRejectionReason(null); // limpiar rechazo
            businessRepository.save(business);

            emailService.sendEmail(
                    user.getEmail(),
                    EmailMessages.getStatusSubject("Negocio Aprobado"),
                    EmailMessages.getApprovalMessage(user.getName())
            );

        } else {
            if (request.rejectionReason() == null || request.rejectionReason().isBlank()) {
                throw new ClientException("La razón de rechazo es obligatoria", HttpStatus.BAD_REQUEST);
            }

            business.setValidationStatus(ValidationStatus.REJECTED);
            business.setRejectionReason(request.rejectionReason());
            businessRepository.save(business);

            emailService.sendEmail(
                    user.getEmail(),
                    EmailMessages.getStatusSubject("Negocio Rechazado"),
                    EmailMessages.getRejectionMessage(user.getName(), request.rejectionReason())
            );
        }
    }

    /**
     * Obtener detalles de un negocio
     */
    public BusinessDTO getBusinessDetails(Long businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ClientException("Negocio no encontrado", HttpStatus.NOT_FOUND));

        return mapToBusinessDTO(business);
    }

    /**
     * Mapea la entidad Business a DTO
     */
    private BusinessDTO mapToBusinessDTO(Business business) {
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
                .rejectionReason(business.getRejectionReason())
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
}
