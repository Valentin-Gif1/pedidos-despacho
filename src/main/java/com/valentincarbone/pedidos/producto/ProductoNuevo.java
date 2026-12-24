package com.valentincarbone.pedidos.producto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductoNuevo(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 80) String nombre,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precio,
        @NotNull @PositiveOrZero Integer stock) {
}
