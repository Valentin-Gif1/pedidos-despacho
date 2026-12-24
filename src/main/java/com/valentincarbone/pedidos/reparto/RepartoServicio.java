package com.valentincarbone.pedidos.reparto;

import com.valentincarbone.pedidos.pedido.PedidoServicio;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepartoServicio {

    private final RepartoRepositorio repartos;
    private final PedidoServicio pedidos;

    public RepartoServicio(RepartoRepositorio repartos, PedidoServicio pedidos) {
        this.repartos = repartos;
        this.pedidos = pedidos;
    }

    @Transactional(readOnly = true)
    public List<Reparto> listar() {
        return repartos.listar();
    }

    /** Todo o nada: si un pedido no está PREPARADO, el reparto no se crea. */
    @Transactional
    public Reparto crear(RepartoNuevo nuevo) {
        long id = repartos.insertar(nuevo);
        nuevo.pedidoIds().stream().sorted().forEach(pedidoId -> pedidos.despachar(pedidoId, id));
        return new Reparto(id, nuevo.fecha(), nuevo.chofer(), nuevo.vehiculo(), nuevo.pedidoIds().size(), 0);
    }
}
