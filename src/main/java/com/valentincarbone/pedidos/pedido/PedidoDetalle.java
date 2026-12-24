package com.valentincarbone.pedidos.pedido;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PedidoDetalle(PedidoResumen pedido, List<Item> items, List<Cambio> historial) {

    public record Item(long productoId, String producto, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    public record Cambio(EstadoPedido estado, OffsetDateTime cambiadoEn) {
    }
}
