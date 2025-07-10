package com.app.municipio.modules.users.controllers;

import com.app.municipio.modules.users.dto.UserRegisterDto;
import com.app.municipio.modules.users.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Endpoints for controlling user operations")
public class UserController {
    private final UserService service;

    @PreAuthorize("permitAll()")
    @PostMapping("/register")
    @Operation(
            summary = "Register",
            description = "Register a new user",
            tags = {"Users"},
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "User data to register",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UserRegisterDto.class)
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "User created successfully",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = UserRegisterDto.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Error in the dto fields, non-compliance with validations",
                            content = @Content(mediaType = "application/json")

                    )

            }
    )
    public ResponseEntity<String> register(
            @RequestBody @Valid UserRegisterDto data
    ) {
        service.registerUser(data);
        return ResponseEntity.ok("Usuario creado exitosamente");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create-new-admin")
    @Operation(
            summary = "Create New Admin",
            description = "Register a new admin user",
            tags = {"Users"},
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "User data to register",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UserRegisterDto.class)
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "User created successfully",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = UserRegisterDto.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Error in the dto fields, non-compliance with validations",
                            content = @Content(mediaType = "application/json")

                    )

            }
    )
    public ResponseEntity<String> createNewAdmin(
            @RequestBody UserRegisterDto data
    ) {
        service.registerAdmin(data);
        return ResponseEntity.ok("Nuevo administrador creado exitosamente");
    }
}
