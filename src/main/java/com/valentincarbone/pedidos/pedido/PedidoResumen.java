package com.valentincarbone.pedidos.pedido;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Una fila del listado de pedidos. */
public record PedidoResumen(
        long id, String cliente, String localidad, EstadoPedido estado,
        OffsetDateTime creadoEn, Long repartoId, int unidades, BigDecimal total) {
}
