package com.app.municipio.modules.business.services;

import com.app.municipio.application.cloudinary.CloudinaryService;
import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.modules.business.dto.Request.BusinessDeletionRequestDTO;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.BusinessDeletionRequest;
import com.app.municipio.modules.business.models.enums.DeletionRequestStatus;
import com.app.municipio.modules.business.repositories.BusinessDeletionRequestRepository;
import com.app.municipio.modules.business.repositories.BusinessRepository;
import com.app.municipio.modules.photos.models.Photo;
import com.app.municipio.modules.photos.repository.PhotoRepository;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.repositories.UsersRepository;
import com.app.municipio.modules.users.services.AuthService;
import com.app.municipio.utils.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
@Log4j2
public class BusinessDeletionService {

    private final BusinessRepository businessRepository;
    private final BusinessDeletionRequestRepository deletionRequestRepository;
    private final UsersRepository usersRepository;
    private final AuthService authService;

    private final CloudinaryService cloudinaryService;
    private final PhotoRepository photoRepository;
    private final EmailService emailService;

    /* ========================================================
       1) CREAR SOLICITUD DE ELIMINACIÓN (USER o ADMIN)
       ======================================================== */
    public void requestDeletion(Long businessId, String motivo, String justificacion) {
        var who = authService.getAuthenticatedUser();
        String currentUsername = who.getUsername();
        boolean isAdmin = hasRole(who.getRoles(), "ADMIN");

        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ClientException("Negocio no encontrado", HttpStatus.NOT_FOUND));

        // Si NO es admin, debe ser el dueño del negocio
        if (!isAdmin && !business.getUser().getUsername().equalsIgnoreCase(currentUsername)) {
            throw new ClientException("No tienes permiso para eliminar este negocio", HttpStatus.FORBIDDEN);
        }

        // Evitar duplicados en estado PENDING
        if (deletionRequestRepository.existsByBusinessIdAndStatus(businessId, DeletionRequestStatus.PENDING)) {
            throw new ClientException("Ya existe una solicitud pendiente para este negocio", HttpStatus.CONFLICT);
        }

        // El solicitante será quien llama (admin o dueño)
        AppUser requester = usersRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new ClientException("Solicitante no encontrado", HttpStatus.NOT_FOUND));

        BusinessDeletionRequest req = BusinessDeletionRequest.builder()
                .business(business)
                .requester(requester)
                .motivo(motivo)
                .justificacion(justificacion)
                .status(DeletionRequestStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        deletionRequestRepository.save(req);

        String destinatario = isAdmin ? business.getUser().getEmail() : requester.getEmail();
        log.info("Solicitud de eliminación creada: businessId={}, requester={}, admin?={}",
                businessId, requester.getUsername(), isAdmin);

        // Enviar correo de recepción
        emailService.sendEmail(
                destinatario,
                "Solicitud de eliminación recibida",
                (isAdmin ? "Un administrador inició una solicitud" : "Tu solicitud ha sido registrada")
                        + " para el negocio \"" + business.getCommercialName() + "\".\n"
                        + "Motivo: " + motivo + "\n"
                        + "Justificación: " + justificacion
        );
    }

    /* =========================================
       2) LISTAR SOLICITUDES (ADMIN, DTO LIMPIO)
       ========================================= */
    @Transactional(readOnly = true)
    public List<BusinessDeletionRequestDTO> getRequestsByStatus(DeletionRequestStatus status) {
        return deletionRequestRepository.findAllByStatus(status).stream()
                .map(req -> new BusinessDeletionRequestDTO(
                        req.getId(),
                        req.getBusiness().getCommercialName(),
                        req.getMotivo(),
                        req.getJustificacion(),
                        req.getStatus(),
                        req.getRequester() != null ? req.getRequester().getEmail() : null
                ))
                .toList();
    }

    /* =================================================
       3) DECIDIR (APROBAR O RECHAZAR) SOLICITUD (ADMIN)
       ================================================= */
    public void decide(Long requestId, boolean approve, String decisionJustification) {
        // Admin actual (auditoría)
        String adminUsername = authService.getAuthenticatedUser().getUsername();
        AppUser admin = usersRepository.findByUsername(adminUsername)
                .orElseThrow(() -> new ClientException("Administrador no encontrado", HttpStatus.NOT_FOUND));

        BusinessDeletionRequest req = deletionRequestRepository.findById(requestId)
                .orElseThrow(() -> new ClientException("Solicitud no encontrada", HttpStatus.NOT_FOUND));

        if (req.getStatus() != DeletionRequestStatus.PENDING) {
            throw new ClientException("Esta solicitud ya fue procesada", HttpStatus.BAD_REQUEST);
        }

        Business business = req.getBusiness();

        // Datos para correos
        String businessName = business.getCommercialName();
        String motivoOriginal = req.getMotivo();
        String justificacionOriginal = req.getJustificacion();
        String destinatario = (req.getRequester() != null) ? req.getRequester().getEmail() : null;

        // Marcar decisión y fecha
        req.setDecidedBy(admin);
        req.setDecidedAt(LocalDateTime.now());

        if (approve) {
            req.setStatus(DeletionRequestStatus.APPROVED);
            deletionRequestRepository.save(req);

            //  BORRAR ASSETS DEL NEGOCIO EN CLOUDINARY (si falla => excepción => rollback)
            deleteBusinessAssetsOrThrow(business);

            // ELIMINAR TODAS LAS SOLICITUDES DEL NEGOCIO (liberar FK)
            deletionRequestRepository.deleteAllByBusinessId(business.getId());

            // ELIMINAR NEGOCIO (Photos se eliminan por orphanRemoval=true)
            businessRepository.delete(business);
            log.info("Negocio eliminado: id={}, nombre='{}'", business.getId(), businessName);

            // EMAIL APROBADO
            emailService.sendEmail(
                    destinatario,
                    "Eliminación de negocio aprobada",
                    "Se aprobó la eliminación del negocio \"" + businessName + "\".\n"
                            + "Motivo original: " + motivoOriginal + "\n"
                            + "Justificación original: " + justificacionOriginal + "\n"
                            + (decisionJustification != null ? "Observación del administrador: " + decisionJustification : "")
            );

        } else {
            req.setStatus(DeletionRequestStatus.REJECTED);
            deletionRequestRepository.save(req);

            log.info("Solicitud rechazada: requestId={}, businessId={}, decidedBy={}",
                    req.getId(), business.getId(), admin.getUsername());

            // EMAIL RECHAZADO
            emailService.sendEmail(
                    destinatario,
                    "Solicitud de eliminación rechazada",
                    "Se rechazó la eliminación del negocio \"" + businessName + "\".\n"
                            + "Motivo original: " + motivoOriginal + "\n"
                            + "Justificación original: " + justificacionOriginal + "\n"
                            + (decisionJustification != null ? "Justificación del rechazo: " + decisionJustification : "")
            );
        }
    }

    /** Elimina todas las imágenes del negocio en Cloudinary. Si alguna falla, lanza excepción para forzar rollback. */
    private void deleteBusinessAssetsOrThrow(Business business) {
        boolean allOk = true;
        List<Photo> photos = business.getPhotos();

        if (photos != null && !photos.isEmpty()) {
            for (Photo p : photos) {
                String publicId = p.getPublicId();
                if (publicId == null || publicId.isBlank()) {
                    log.warn("Photo sin publicId (id={}): no se puede eliminar en Cloudinary", p.getId());
                    continue;
                }

                // Derivar resourceType simple
                String resourceType = "image";
                String ft = p.getFileType();
                if (ft != null && ft.toLowerCase().contains("pdf")) resourceType = "raw";

                try {
                    var res = cloudinaryService.deleteFile(publicId, resourceType);
                    Object result = (res != null ? res.get("result") : null);
                    boolean ok = "ok".equals(result) || "not_found".equals(result);
                    log.info("Cloudinary destroy (publicId={}, type={}) -> {}", publicId, resourceType, ok ? "OK" : "FAIL");
                    allOk &= ok;
                } catch (Exception e) {
                    log.error("Error Cloudinary al eliminar publicId={}: {}", publicId, e.getMessage(), e);
                    allOk = false;
                }
            }
        } else {
            log.info("Negocio id={} no tiene fotos registradas.", business.getId());
        }

        if (!allOk) {
            log.error("Falló la eliminación de una o más imágenes en Cloudinary. Se fuerza rollback.");
            throw new ClientException("No se pudieron eliminar todas las imágenes del negocio", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /* ===== Utils ===== */
    private boolean hasRole(List<String> roles, String role) {
        return roles.stream().anyMatch(r -> r.equalsIgnoreCase(role) || r.equalsIgnoreCase("ROLE_" + role));
    }
}
