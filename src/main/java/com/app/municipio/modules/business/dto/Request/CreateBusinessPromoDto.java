package com.app.municipio.modules.business.dto.Request;
import com.app.municipio.modules.business.models.enums.PromoType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.validator.constraints.Length;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateBusinessPromoDto {

    @NotNull
    private Long id;

    @NotNull
    private Long businessId;

    @NotNull
    private PromoType tipoPromocion;

    @NotNull
    @NotEmpty
    @Length(min = 1, max = 50)
    private String tituloPromocion;

    @NotNull
    private LocalDate fechaPromoInicio;

    @NotNull
    private LocalDate fechaPromoFin;

    @Length(min = 1, max = 50)
    private String condiciones;

}
