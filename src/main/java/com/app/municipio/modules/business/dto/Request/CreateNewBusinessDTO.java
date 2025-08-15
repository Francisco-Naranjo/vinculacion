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
import org.hibernate.validator.constraints.Length;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateNewBusinessDTO {

    @NotNull
    private Long categoryId;

    @NotNull
    @Length(min = 1, max = 50)
    private String commercialName;

    @NotNull
    @Length(min = 2, max = 30)
    private String representativeName;

    @PhoneNumber
    private String phone;

    @Email
    private String email;

    @NotNull
    @Length(min = 2, max = 100)
    private String parishCommunitySector;

    private String facebook;
    private String instagram;
    private String tiktok;
    private String website;

    @Length(min = 1, max = 100)
    private String description;

    @NotNull
    private Boolean acceptsWhatsappOrders;

    private String whatsappNumber;

    @NotNull
    @Pattern(regexp = "NO|SI|BAJO_PEDIDO", message = "deliveryService debe ser NO, SI o BAJO_PEDIDO")
    private String deliveryService;

    @NotNull
    @Pattern(regexp = "NO|FERIAS|LOCAL_FIJO", message = "salePlace debe ser NO, FERIAS o LOCAL_FIJO")
    private String salePlace;

    @NotNull
    private Boolean receivedUdelSupport;

    @Length(max = 200)
    private String udelSupportDetails;

    @NotNull
    private LocalDate registrationDate;

    @NotNull
    private String address;

    private String googleMapsCoordinates;

    @NotNull
    private List<String> schedules;

    // Productos / servicios
    private List<ProductServiceDTO> productsServices;
}

