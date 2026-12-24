package com.valentincarbone.pedidos.reparto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;

public record RepartoNuevo(
        @NotNull LocalDate fecha,
        @NotBlank @Size(max = 80) String chofer,
        @Size(max = 40) String vehiculo,
        @NotEmpty Set<@NotNull Long> pedidoIds) {
}
