package com.app.municipio.modules.users.controllers;

import java.util.List;

import com.app.municipio.modules.users.dto.WhoAmIDto;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @Operation(summary = "Listar usuarios pendientes",
            description = "Obtiene todos los usuarios con estado 'pendiente de aprobación'",
            tags = {"Admin"},
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Lista de usuarios pendientes",
                            content = @Content(
                                    mediaType = "application/json",
                                    array = @ArraySchema(schema = @Schema(implementation = PendingUserResponse.class))
                            )
                    )}
    )
    @GetMapping("/pending")
    public ResponseEntity<List<PendingUserResponse>> getPendingUsers() {
        return ResponseEntity.ok(service.getPendingUsers());
    }

    @Operation(summary = "Aprobar usuario",
            description = "Endpoint para aprobar usuarios pendientes",
            tags = {"Admin"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Usuario aprobado"),
                    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
            }
    )
    @PostMapping("/approve/{userId}")
    public ResponseEntity<String> approveUser(@PathVariable Long userId) {
        service.processUserApproval(new UserApprovalRequest(userId, true, null));
        return ResponseEntity.ok("Usuario aprobado exitosamente");
    }

    @Operation(summary = "Rechazar usuario",
            description = "Endpoint para rechazar usuarios pendientes",
            tags = {"Admin"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Usuario rechazado"),
                    @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
            }
    )
    @DeleteMapping("/reject/{userId}")
    public ResponseEntity<String> rejectUser(@PathVariable Long userId) {
        service.processUserApproval(new UserApprovalRequest(userId, false, "Rechazado por administrador"));
        return ResponseEntity.ok("Usuario rechazado exitosamente");
    }

    @GetMapping("/get-user-by-id/{id}")
    @Operation(
            summary = "Get User By ID",
            description = "Get user details by ID (admin only)",
            tags = {"Admin"},
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "User found",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = WhoAmIDto.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "User not found",
                            content = @Content(mediaType = "application/json")
                    )
            }
    )
    public ResponseEntity<WhoAmIDto> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getUserDetailsById(id));
    }
}