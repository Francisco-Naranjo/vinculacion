package com.app.municipio.modules.business.controllers;

import com.app.municipio.application.exceptions.ApResponse;
import com.app.municipio.application.utils.Response;
import com.app.municipio.modules.business.dto.Request.CreateNewBusinessDTO;
import com.app.municipio.modules.business.services.BusinessService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/business")
@Tag(name = "Business", description = "Endpoints para la gestión de negocios")
public class BusinessController {

    private final BusinessService businessService;
    private final ObjectMapper objectMapper;

    @Operation(
            summary = "Listar negocios públicos por categoría",
            description = "Obtiene una lista paginada de negocios visibles públicamente. Si se proporciona `category`, filtrará por esa categoría.",
            tags = {"Business"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Negocios listados exitosamente",
                            content = @Content(mediaType = "application/json")),
                    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
                            content = @Content(mediaType = "application/json"))
            }
    )
    @GetMapping("/public-list-by-category")
    public ResponseEntity<ApResponse> listPublicBusinessesByCategory(
            @Parameter(description = "Nombre de la categoría (opcional)") @RequestParam @Nullable String category,
            @Parameter(description = "Número de página (0-index)") @RequestParam int page,
            @Parameter(description = "Tamaño de la página") @RequestParam int size
    ) {
        return Response.success(
                "Businesses listed successfully",
                businessService.listPublicBusinesses(category, PageRequest.of(page, size))
        );
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Listar negocios de manera privada por categoría",
            description = "Obtiene una lista paginada de negocios, filtrando según permisos del usuario autenticado. Si es un usuario común, solo ve sus propios negocios.",
            tags = {"Business"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Negocios listados exitosamente",
                            content = @Content(mediaType = "application/json")),
                    @ApiResponse(responseCode = "401", description = "No autenticado"),
                    @ApiResponse(responseCode = "403", description = "No autorizado")
            }
    )
    @GetMapping("/private-list-by-category")
    public ResponseEntity<ApResponse> listPrivateBusinessesByCategory(
            @Parameter(description = "Nombre de la categoría (opcional)") @RequestParam @Nullable String category,
            @Parameter(description = "Número de página (0-index)") @RequestParam int page,
            @Parameter(description = "Tamaño de la página") @RequestParam int size
    ) {
        return Response.success(
                "Businesses listed successfully",
                businessService.listPrivateBusinesses(category, PageRequest.of(page, size))
        );
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Crear un nuevo negocio",
            description = """
                Permite a un usuario autenticado registrar un nuevo negocio.
                Requiere datos en formato JSON (campo `business`) y archivos adjuntos:
                - logoFile (opcional)
                - signatureFile (obligatorio)
                - cedulaFile (obligatorio)
                - productPhotos (opcional, múltiples archivos)
                """,
            tags = {"Business"},
            requestBody = @RequestBody(
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(implementation = CreateNewBusinessDTO.class)
                    )
            ),
            responses = {
                    @ApiResponse(responseCode = "201    ", description = "Negocio creado exitosamente"),
                    @ApiResponse(responseCode = "400", description = "Datos inválidos o error al subir archivos"),
                    @ApiResponse(responseCode = "401", description = "No autenticado")
            }
    )

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApResponse> createBusiness(
            @RequestPart("business") String businessJson,
            @RequestPart(value = "logoFile", required = false) MultipartFile logoFile,
            @RequestPart(value = "signatureFile") @NotNull MultipartFile signatureFile,
            @RequestPart(value = "cedulaFile") @NotNull MultipartFile cedulaFile,
            @RequestPart(value = "productPhotos") MultipartFile[] productPhotos
    ) {
        try {
            CreateNewBusinessDTO dto = objectMapper.readValue(businessJson, CreateNewBusinessDTO.class);
            String message = businessService.createBusiness(dto, logoFile, signatureFile, cedulaFile, productPhotos);

            return Response.success(message, HttpStatus.CREATED);
        } catch (Exception e) {
            return Response.badRequest("Error creating business: " + e.getMessage());
        }
    }
}

