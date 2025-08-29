package com.app.municipio.modules.business.controllers;

import com.app.municipio.application.exceptions.ApResponse;
import com.app.municipio.application.utils.Response;
import com.app.municipio.modules.business.dto.Request.CreateBusinessPromoDto;
import com.app.municipio.modules.business.models.enums.PromoType;
import com.app.municipio.modules.business.services.BusinessPromotionService;
import com.app.municipio.modules.users.models.AppUser;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/promotions/business")
@Tag(name = "Promotions", description = "Endpoints para la gestión de promociones de los negocios")
public class BusinessPromotionController {

    private final BusinessPromotionService businessPromotionService;

    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Listar promociones activas por id de negocio (privado)",
            description = "Obtiene una lista de todas las promociones activas del negocio ",
            tags = {"Promotions"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Promociones listadas exitosamente",
                            content = @Content(mediaType = "application/json")),
                    @ApiResponse(responseCode = "401", description = "No autenticado"),
                    @ApiResponse(responseCode = "403", description = "No autorizado")
            }
    )
    @GetMapping("/private")
    public ResponseEntity<ApResponse> listPromXBusinessId(
            @RequestParam(required = false) Long businessId
    ) {
        try{
        return Response.success(
                "Promociones listadas exitosamente",
                businessPromotionService.listPromXBusinessId(businessId)
        );
        } catch (Exception e) {
            return Response.badRequest("Error al consultar promoción de negocio: " + e.getMessage());
        }
    }



    @PreAuthorize("permitAll()")
    @Operation(
            summary = "Listar promociones activas con o sin filtro (publico)",
            description = "Obtiene una lista de todas las promociones activas de los negocios, si no envian el tipo de promoción trae todo",
            tags = {"Promotions"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Promociones listadas exitosamente",
                            content = @Content(mediaType = "application/json")),
                    @ApiResponse(responseCode = "401", description = "No autenticado"),
                    @ApiResponse(responseCode = "403", description = "No autorizado")
            }
    )
    @GetMapping("/public")
    public ResponseEntity<ApResponse> listPublicBusinessProm(
            @RequestParam(required = false) PromoType promotionType
    ) {
        try{
        return Response.success(
                "Promociones listadas exitosamente",
                businessPromotionService.listPublicBusinessesProms(promotionType)
        );
        } catch (Exception e) {
            return Response.badRequest("Error al consultar promoción de negocio: " + e.getMessage());
        }
    }


    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Agregar promociones al negocio",
            description = """
                        Permite a un usuario autenticado registrar una nueva promo a su negocio.
                        - **businessId**: id del negocio
                        - **tipoPromocion**: tipo de promocion diponible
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
    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApResponse> createBusinessPromo(
            @Parameter(description = "Datos de la promo en formato JSON", required = true, schema = @Schema(implementation = CreateBusinessPromoDto.class))
            @RequestPart CreateBusinessPromoDto dto,

            @Parameter(description = "Foto de la promoción (JPG/PNG, max 2MB)", required = true)
            @RequestPart MultipartFile photo,

            @AuthenticationPrincipal AppUser user
    ) {
        try {
            String message = businessPromotionService.createBusinessPromo(dto, photo, user.getId());
            return Response.success(message, HttpStatus.CREATED);
        } catch (Exception e) {
            return Response.badRequest("Error al crear promoción de negocio: " + e.getMessage());
        }
    }
    @PreAuthorize("permitAll()")
    @Operation(
            summary = "Buscar promociones activas con filtros dinámicos",
            description = """
                        Permite obtener promociones activas aplicando filtros opcionales:
                        - **promotionType**: filtra por tipo de promoción (2x1, DESCUENTO_FIJO, COMBO, etc.)
                        - **categoryId**: filtra por categoría de negocio (ejemplo: salud, mecánicas, textil, etc.)
                        - Si no se envían filtros, retorna todas las promociones activas.
                     """,
            tags = {"Promotions"},
            responses = {
                    @ApiResponse(responseCode = "200", description = "Promociones listadas exitosamente",
                            content = @Content(mediaType = "application/json")),
                    @ApiResponse(responseCode = "401", description = "No autenticado"),
                    @ApiResponse(responseCode = "403", description = "No autorizado")
            }
    )
    @GetMapping("/public/search")
    public ResponseEntity<ApResponse> searchPromotions(
            @Parameter(description = "Tipo de promoción (ej: DESCUENTO_FIJO, COMBO, 2X1)") 
            @RequestParam(required = false) PromoType promotionType,

            @Parameter(description = "ID de la categoría de negocio (ej: salud, mecánicas, textil)") 
            @RequestParam(required = false) Long categoryId
    ) {
        try {
            return Response.success(
                    "Promociones filtradas exitosamente",
                    businessPromotionService.searchPromotions(promotionType, categoryId)
            );
        } catch (Exception e) {
            return Response.badRequest("Error al buscar promociones: " + e.getMessage());
        }
    }

}
