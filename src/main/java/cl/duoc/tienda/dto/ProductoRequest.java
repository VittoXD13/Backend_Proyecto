package cl.duoc.tienda.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductoRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Size(max = 1000) String descripcion,
        @NotNull @DecimalMin("1.00") BigDecimal precio,
        @Min(0) @Max(100) Integer descuento,
        @NotNull @Min(0) Integer stock,
        @NotBlank @Size(max = 80) String categoria,
        @NotBlank @Size(max = 500) String imagen,
        @Min(0) Integer orden
) {
}
