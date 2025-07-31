package com.app.municipio.modules.users.controllers;

import com.app.municipio.application.exceptions.ApResponse;
import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.application.utils.Response;
import com.app.municipio.application.utils.ResponseEntityUtils;
import com.app.municipio.modules.users.dto.WhoAmIDto;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.services.DocumentsService;
import com.app.municipio.modules.users.services.SignedDocumentsService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.municipio.modules.users.dto.Request.UserApprovalRequest;
import com.app.municipio.modules.users.dto.Responses.PendingUserResponse;
import com.app.municipio.modules.users.services.AdminService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Endpoints for controlling admin operations")
public class AdminController {
        private final AdminService service;
        private final DocumentsService documentsService;
        private final SignedDocumentsService signedDocumentsService;

        @Operation(summary = "Listar usuarios pendientes", description = "Obtiene todos los usuarios con estado 'pendiente de aprobación' (paginado)", tags = {
                        "Admin" }, responses = {
                                        @ApiResponse(responseCode = "200", description = "Lista paginada de usuarios pendientes", content = @Content(mediaType = "application/json")),
                                        @ApiResponse(responseCode = "400", description = "Parámetros de paginación inválidos")
                        })
        @GetMapping("/pending")
        public ResponseEntity<Page<PendingUserResponse>> getPendingUsers(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                return ResponseEntity.ok(service.getPendingUsers(page, size));
        }

        @Operation(summary = "Aprobar usuario", description = "Endpoint para aprobar usuarios pendientes (solo usuarios no habilitados)", tags = {
                        "Admin" }, responses = {
                                        @ApiResponse(responseCode = "200", description = "Usuario aprobado exitosamente"),
                                        @ApiResponse(responseCode = "404", description = "Usuario no encontrado"),
                                        @ApiResponse(responseCode = "400", description = "El usuario ya está habilitado")
                        })
        @PostMapping("/approve/{userId}")
        public ResponseEntity<ApResponse> approveUser(@PathVariable Long userId) {
                try {
                        service.processUserApproval(new UserApprovalRequest(userId, true, null));
                        return Response.success("Usuario aprobado exitosamente");
                } catch (ClientException e) {
                        return Response.badRequest(e.getMessage());
                }
        }

        @Operation(summary = "Rechazar usuario", description = "Endpoint para rechazar usuarios pendientes (solo usuarios no habilitados)", tags = {
                        "Admin" }, responses = {
                                        @ApiResponse(responseCode = "200", description = "Usuario rechazado exitosamente"),
                                        @ApiResponse(responseCode = "404", description = "Usuario no encontrado"),
                                        @ApiResponse(responseCode = "400", description = "El usuario ya está habilitado")
                        })
        @DeleteMapping("/reject/{userId}")
        public ResponseEntity<ApResponse> rejectUser(@PathVariable Long userId) {
                try {
                        service.processUserApproval(new UserApprovalRequest(userId, false, null));
                        return Response.success("Usuario rechazado exitosamente");
                } catch (ClientException e) {
                        return Response.badRequest(e.getMessage());
                }
        }

        @GetMapping("/get-user-by-id/{id}")
        @Operation(summary = "Get User By ID", description = "Get user details by ID (admin only)", tags = {
                        "Admin" }, responses = {
                                        @ApiResponse(responseCode = "200", description = "User found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = WhoAmIDto.class))),
                                        @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json"))
                        })
        public ResponseEntity<WhoAmIDto> getUserById(@PathVariable Long id) {
                return ResponseEntity.ok(service.getUserDetailsById(id));
        }

        @GetMapping("/get-user-identity-document")
        @Operation(
                summary = "Get User Identity Document",
                description = "Retrieves the identity document file uploaded by a specific user (Admin only)",
                tags = {"Admin"},
                responses = {
                        @ApiResponse(
                                responseCode = "200",
                                description = "Identity document retrieved successfully",
                                content = @Content(
                                        mediaType = "application/octet-stream",
                                        schema = @Schema(type = "string", format = "binary")
                                )
                        ),
                        @ApiResponse(
                                responseCode = "404",
                                description = "User not found or document not available",
                                content = @Content(mediaType = "application/json")
                        ),
                        @ApiResponse(
                                responseCode = "403",
                                description = "Access denied - Admin role required",
                                content = @Content(mediaType = "application/json")
                        )
                }
        )
        public ResponseEntity<ByteArrayResource> getIdentityDocument(
                @Parameter(description = "ID of the user whose document is requested", required = true)
                @RequestParam Long userId
        ) {
                return ResponseEntityUtils.resource(documentsService.getIdentityDocumentFile(userId));
        }

        @GetMapping("/get-user-certificate")
        @Operation(
                summary = "Get User Certificate",
                description = "Retrieves the certificate file uploaded by the authenticated user",
                tags = {"Admin"},
                responses = {
                        @ApiResponse(
                                responseCode = "200",
                                description = "Certificate retrieved successfully",
                                content = @Content(
                                        mediaType = "application/octet-stream",
                                        schema = @Schema(type = "string", format = "binary")
                                )
                        ),
                        @ApiResponse(
                                responseCode = "404",
                                description = "Certificate not found for the user",
                                content = @Content(mediaType = "application/json")
                        ),
                        @ApiResponse(
                                responseCode = "401",
                                description = "Authentication required",
                                content = @Content(mediaType = "application/json")
                        )
                }
        )

        public ResponseEntity<ByteArrayResource> getCertificate(
                @Parameter(hidden = true) @AuthenticationPrincipal AppUser user
        ) {
                return ResponseEntityUtils.resource(documentsService.getCertificateFile(user.getId()));
        }
        @GetMapping("/signed-documents/review")
        @Operation(
                summary = "Ver documento firmado del usuario",
                description = "Permite al administrador visualizar o descargar el documento firmado de un usuario",
                tags = {"Admin"},
                responses = {
                        @ApiResponse(responseCode = "200", description = "Documento firmado obtenido exitosamente"),
                        @ApiResponse(responseCode = "404", description = "Documento no encontrado"),
                        @ApiResponse(responseCode = "403", description = "Solo admins pueden acceder")
                }
        )
        public ResponseEntity<ByteArrayResource> reviewSignedDocument(@RequestParam Long userId) {
                var file = signedDocumentsService.getSignedDocumentFile(userId); // usa el metodo ya existente
                return ResponseEntityUtils.resource(file); // ya usas esta utilidad en otros métodos
        }
        @PostMapping("/signed-documents/review")
        @Operation(summary = "Revisar documento firmado (aprobar o rechazar)", description = "Permite al admin aprobar o rechazar un documento firmado de un usuario", tags = { "Admin" })
        public ResponseEntity<ApResponse> reviewSignedDocument(
                @RequestParam Long userId,
                @RequestParam Boolean approved
        ) {
                try {
                        signedDocumentsService.reviewSignedDocument(userId, approved);
                        String msg = approved ? "Documento firmado aprobado correctamente" : "Documento firmado rechazado correctamente";
                        return Response.success(msg);
                } catch (ClientException e) {
                        return Response.badRequest(e.getMessage());
                }
        }

}