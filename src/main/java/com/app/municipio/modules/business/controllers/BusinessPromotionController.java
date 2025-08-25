package com.app.municipio.modules.business.controllers;

import com.app.municipio.application.exceptions.ApResponse;
import com.app.municipio.application.utils.Response;
import com.app.municipio.modules.business.dto.Request.CreateBusinessPromoDto;
import com.app.municipio.modules.business.dto.Request.CreateNewBusinessDTO;
import com.app.municipio.modules.business.services.BusinessPromotionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/business/promotions")
@Tag(name = "Promotions", description = "Endpoints para la gestión de promociones de los negocios")
public class BusinessPromotionController {

    private final BusinessPromotionService businessPromotionService;

    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Agregar promociones al negocio",
            description = """
                        Permite a un usuario autenticado registrar una nueva promo a su negocio.
                        El envío debe realizarse como `multipart/form-data` con:
                        - **id**: id del negocio
                        - **idTipoPromocion**: tipo de promocion diponible
                        - `tituloPromocion` (String) → **NOT NULL**
                        - `fechaPromoInicio` (Date) → **NOT NULL**
                        - `fechaPromoFin` (Date) → **NOT NULL**
                        - `condiciones` (String) → **NOT NULL**
                     """,
            tags = {"Promotions"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Negocios listados exitosamente",
                            content = @Content(mediaType = "application/json")),
                    @ApiResponse(responseCode = "401", description = "No autenticado"),
                    @ApiResponse(responseCode = "403", description = "No autorizado")
            }
    )
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApResponse> createBusiness(
            @Parameter(description = "Datos de la promo en formato JSON", required = true, schema = @Schema(implementation = CreateNewBusinessDTO.class))
            @Valid @RequestBody CreateBusinessPromoDto dto
    ) {
        try {
            String message = businessPromotionService.createBusinessPromo(dto);
            return Response.success(message, HttpStatus.CREATED);
        } catch (Exception e) {
            return Response.badRequest("Error creating business promotion: " + e.getMessage());
        }
    }

}
