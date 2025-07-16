package com.app.municipio.modules.users.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.municipio.application.exceptions.ClientException;
import com.app.municipio.modules.users.dto.Request.UserApprovalRequest;
import com.app.municipio.modules.users.dto.Responses.PendingUserResponse;
import com.app.municipio.modules.users.models.AppUser;
import com.app.municipio.modules.users.models.enums.UserRoles;
import com.app.municipio.modules.users.repositories.UsersRepository;
import com.app.municipio.modules.users.services.AdminService;
import com.app.municipio.modules.users.services.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService; // Usa el servicio en lugar del repositorio directamente

    @Operation(summary = "Listar usuarios pendientes", 
        description = "Obtiene todos los usuarios con estado 'pendiente de aprobación'", 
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
        return ResponseEntity.ok(adminService.getPendingUsers());
    }

    @Operation(summary = "Aprobar usuario", 
        description = "Endpoint para aprobar usuarios pendientes", 
        responses = {
            @ApiResponse(responseCode = "200", description = "Usuario aprobado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
        }
    )
    @PostMapping("/approve/{userId}")
    public ResponseEntity<String> approveUser(@PathVariable Long userId) {
        adminService.processUserApproval(new UserApprovalRequest(userId, true, null));
        return ResponseEntity.ok("Usuario aprobado exitosamente");
    }

    @Operation(summary = "Rechazar usuario",
        description = "Endpoint para rechazar usuarios pendientes",
        responses = {
            @ApiResponse(responseCode = "200", description = "Usuario rechazado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
        }
    )
    @DeleteMapping("/reject/{userId}")
    public ResponseEntity<String> rejectUser(@PathVariable Long userId) {
        adminService.processUserApproval(new UserApprovalRequest(userId, false, "Rechazado por administrador"));
        return ResponseEntity.ok("Usuario rechazado exitosamente");
    }
}