package com.valentincarbone.pedidos.pedido;

import java.util.Set;

/** Estados de un pedido y los pasos permitidos entre ellos. */
public enum EstadoPedido {
    PENDIENTE,
    PREPARADO,
    EN_REPARTO,
    ENTREGADO,
    CANCELADO;

    public boolean puedePasarA(EstadoPedido nuevo) {
        return siguientes().contains(nuevo);
    }

    private Set<EstadoPedido> siguientes() {
        return switch (this) {
            case PENDIENTE -> Set.of(PREPARADO, CANCELADO);
            case PREPARADO -> Set.of(EN_REPARTO, CANCELADO);
            // Si no se pudo entregar, vuelve al depósito como PREPARADO.
            case EN_REPARTO -> Set.of(ENTREGADO, PREPARADO);
            case ENTREGADO, CANCELADO -> Set.of();
        };
    }
}
