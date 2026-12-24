package com.valentincarbone.pedidos.pedido;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record PedidoNuevo(@NotNull Long clienteId, @NotEmpty List<@NotNull @Valid Item> items) {

    public record Item(@NotNull Long productoId, @NotNull @Positive @Max(1_000_000) Integer cantidad) {
    }
}
