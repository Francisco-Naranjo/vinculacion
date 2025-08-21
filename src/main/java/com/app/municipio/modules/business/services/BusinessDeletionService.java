package com.app.municipio.modules.business.services;

import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.modules.business.models.Business;
import com.app.municipio.modules.business.models.BusinessDeletionRequest;
import com.app.municipio.modules.business.models.enums.DeletionRequestStatus;
import com.app.municipio.modules.business.repositories.BusinessDeletionRequestRepository;
import com.app.municipio.modules.business.repositories.BusinessRepository;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.repositories.UsersRepository;
import com.app.municipio.modules.users.services.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.app.municipio.modules.business.dto.Request.BusinessDeletionRequestDTO;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessDeletionService {

    private final BusinessRepository businessRepository;
    private final BusinessDeletionRequestRepository deletionRequestRepository;
    private final UsersRepository usersRepository;
    private final AuthService authService;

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
                .requester(requester)                 // << trazabilidad: quién creó la solicitud
                .motivo(motivo)
                .justificacion(justificacion)
                .status(DeletionRequestStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        deletionRequestRepository.save(req);

        // Notificación (stub):
        // - Si la inició el admin → avisamos al dueño del negocio.
        // - Si la inició el dueño → confirmamos al propio dueño.
        String destinatario = isAdmin ? business.getUser().getEmail() : requester.getEmail();
        sendEmailStub(
                destinatario,
                "Solicitud de eliminación recibida",
                (isAdmin ? "Un administrador inició una solicitud" : "Tu solicitud ha sido registrada")
                        + " para el negocio \"" + business.getCommercialName() + "\".\n"
                        + "Motivo: " + motivo + "\n"
                        + "Justificación: " + justificacion
        );
    }

    /* =========================================
       2) LISTAR SOLICITUDES (ADMIN)
       ========================================= */
    @Transactional(readOnly = true)
    public List<BusinessDeletionRequestDTO> getRequestsByStatus(DeletionRequestStatus status) {
        return deletionRequestRepository.findAllByStatus(status).stream()
                .map(req -> new BusinessDeletionRequestDTO(
                        req.getId(),
                        req.getBusiness().getCommercialName(),        // <-- no getName()
                        req.getMotivo(),
                        req.getJustificacion(),
                        req.getStatus(),
                        // puedes devolver email o username del solicitante
                        req.getRequester() != null ? req.getRequester().getEmail() : null
                        // req.getRequester() != null ? req.getRequester().getUsername() : null
                ))
                .toList();
    }


    /* =================================================
       3) DECIDIR (APROBAR O RECHAZAR) SOLICITUD (ADMIN)
       ================================================= */
    @Transactional
    public void decide(Long requestId, boolean approve, String decisionJustification) {
        // Admin actual (para auditoría)
        String adminUsername = authService.getAuthenticatedUser().getUsername();
        AppUser admin = usersRepository.findByUsername(adminUsername)
                .orElseThrow(() -> new ClientException("Administrador no encontrado", HttpStatus.NOT_FOUND));

        // Solicitud
        BusinessDeletionRequest req = deletionRequestRepository.findById(requestId)
                .orElseThrow(() -> new ClientException("Solicitud no encontrada", HttpStatus.NOT_FOUND));

        if (req.getStatus() != DeletionRequestStatus.PENDING) {
            throw new ClientException("Esta solicitud ya fue procesada", HttpStatus.BAD_REQUEST);
        }

        Business business = req.getBusiness();

        // Datos para correo ANTES de eliminar nada
        String businessName        = business.getCommercialName();
        String motivoOriginal      = req.getMotivo();
        String justificacionOriginal = req.getJustificacion();
        String destinatario        = (req.getRequester() != null) ? req.getRequester().getEmail() : null;

        // Marcar quién decidió y cuándo
        req.setDecidedBy(admin);
        req.setDecidedAt(LocalDateTime.now());

        if (approve) {
            req.setStatus(DeletionRequestStatus.APPROVED);
            deletionRequestRepository.save(req);

            // 1) Borra TODAS las solicitudes del negocio (incluida la actual) para liberar la FK
            deletionRequestRepository.deleteAllByBusinessId(business.getId());

            // 2) (opcional) elimina imágenes
            deleteBusinessImagesStub(business);

            // 3) Elimina el negocio (ya no hay filas que lo referencien)
            businessRepository.delete(business);

            // 4) Notifica
            sendEmailStub(
                    destinatario,
                    "Eliminación de negocio aprobada",
                    "Se aprobó la eliminación del negocio \"" + businessName + "\".\n" +
                            "Motivo original: " + motivoOriginal + "\n" +
                            "Justificación original: " + justificacionOriginal + "\n" +
                            (decisionJustification != null ? "Observación: " + decisionJustification : "")
            );

        } else {
            req.setStatus(DeletionRequestStatus.REJECTED);
            deletionRequestRepository.save(req);

            sendEmailStub(
                    destinatario,
                    "Solicitud de eliminación rechazada",
                    "Se rechazó la eliminación del negocio \"" + businessName + "\".\n" +
                            "Motivo original: " + motivoOriginal + "\n" +
                            "Justificación original: " + justificacionOriginal + "\n" +
                            (decisionJustification != null ? "Justificación del rechazo: " + decisionJustification : "")
            );
        }
    }



    /* ===== Utils ===== */
    private boolean hasRole(List<String> roles, String role) {
        // Acepta "ADMIN" o "ROLE_ADMIN", según cómo se guarden en WhoAmIDto
        return roles.stream().anyMatch(r -> r.equalsIgnoreCase(role) || r.equalsIgnoreCase("ROLE_" + role));
    }

    /* ========================================================
       STUB ENVÍO DE EMAILS → Reemplazar por EmailService real
       ======================================================== */
    private void sendEmailStub(String to, String subject, String body) {
        System.out.println("----- EMAIL SIMULADO -----");
        System.out.println("Para: " + to);
        System.out.println("Asunto: " + subject);
        System.out.println("Contenido:\n" + body);
        System.out.println("--------------------------");
    }

    /* ========================================================
       STUB ELIMINAR IMÁGENES → Integrar Cloudinary luego
       ======================================================== */
    private void deleteBusinessImagesStub(Business business) {
        String urls = business.getCarrouselImagesUrls();
        if (urls == null || urls.isBlank()) return;

        String[] images = urls.split(",");
        System.out.println("----- CLOUDINARY SIMULADO -----");
        for (String raw : images) {
            String url = raw.trim();
            if (!url.isEmpty()) {
                System.out.println("Eliminando imagen: " + url);
            }
        }
        System.out.println("--------------------------------");
    }
}
