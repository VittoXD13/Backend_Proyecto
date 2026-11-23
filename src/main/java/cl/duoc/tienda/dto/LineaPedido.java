package cl.duoc.tienda.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record LineaPedido(
        @NotNull @Positive Long productoId,
        @NotNull @Positive Integer cantidad
) {
}
