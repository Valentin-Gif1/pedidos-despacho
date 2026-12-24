package com.valentincarbone.pedidos.pedido;

import jakarta.validation.constraints.NotNull;

public record CambioDeEstado(@NotNull EstadoPedido estado) {
}
