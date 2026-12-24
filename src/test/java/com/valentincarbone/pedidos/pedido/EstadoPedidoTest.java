package com.valentincarbone.pedidos.pedido;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

class EstadoPedidoTest {

    @Test
    void soloPermiteLosPasosDefinidos() {
        Set<String> permitidos = Set.of(
                "PENDIENTE>PREPARADO", "PENDIENTE>CANCELADO", "PREPARADO>EN_REPARTO", "PREPARADO>CANCELADO",
                "EN_REPARTO>ENTREGADO", "EN_REPARTO>PREPARADO");
        for (EstadoPedido desde : EstadoPedido.values()) {
            for (EstadoPedido hasta : EstadoPedido.values()) {
                String paso = desde + ">" + hasta;
                assertEquals(permitidos.contains(paso), desde.puedePasarA(hasta), paso);
            }
        }
    }
}
