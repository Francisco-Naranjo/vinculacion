package com.app.municipio.modules.business.dto.Request;

import io.github.luidmidev.jakarta.validations.EquatorCi;
import io.github.luidmidev.jakarta.validations.PhoneNumber;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateNewBusinessDTO {

    @NotNull
    private Long categoryId;

    @NotNull
    private String commercialName;

    @NotNull
    private String representativeName;

    @NotNull
    @EquatorCi // Validación personalizada para cédula o RUC
    private String identificationNumber;

    @PhoneNumber
    private String phone;

    @Email
    private String email;

    private String parishCommunitySector;

    private String facebook;
    private String instagram;
    private String tiktok;
    private String website;

    private String description;

    private Boolean acceptsWhatsappOrders;

    @Pattern(regexp = "NO|SI|BAJO_PEDIDO", message = "deliveryService debe ser NO, SI o BAJO_PEDIDO")
    private String deliveryService;

    @Pattern(regexp = "NO|FERIAS|LOCAL_FIJO", message = "salePlace debe ser NO, FERIAS o LOCAL_FIJO")
    private String salePlace;

    private Boolean receivedUdelSupport;
    private String udelSupportDetails;

    private LocalDate registrationDate;

    // Productos / servicios
    private List<ProductServiceDTO> productsServices;
}

