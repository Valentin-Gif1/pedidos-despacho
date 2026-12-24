package com.valentincarbone.pedidos.producto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record IngresoDeStock(@NotNull @Positive @Max(1_000_000) Integer cantidad) {
}
