package com.valentincarbone.pedidos.pedido;

import com.valentincarbone.pedidos.cliente.ClienteRepositorio;
import com.valentincarbone.pedidos.error.NoEncontradoException;
import com.valentincarbone.pedidos.error.ReglaDeNegocioException;
import com.valentincarbone.pedidos.producto.ProductoRepositorio;
import com.valentincarbone.pedidos.webhook.WebhookServicio;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoServicio {

    private final PedidoRepositorio pedidos;
    private final ClienteRepositorio clientes;
    private final ProductoRepositorio productos;
    private final WebhookServicio webhooks;
    private final Clock reloj;

    public PedidoServicio(PedidoRepositorio pedidos, ClienteRepositorio clientes, ProductoRepositorio productos,
                          WebhookServicio webhooks, Clock reloj) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.productos = productos;
        this.webhooks = webhooks;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<PedidoResumen> listar(EstadoPedido estado, int limite, int desde) {
        return pedidos.listar(estado, limite, desde);
    }

    @Transactional(readOnly = true)
    public PedidoDetalle ver(long id) {
        return new PedidoDetalle(obtener(id), pedidos.items(id), pedidos.historial(id));
    }

    /** Crea el pedido y descuenta el stock. Si algún producto no alcanza, no se guarda nada. */
    @Transactional
    public PedidoDetalle crear(PedidoNuevo nuevo) {
        clientes.buscar(nuevo.clienteId())
                .orElseThrow(() -> new NoEncontradoException("el cliente", nuevo.clienteId()));
        long distintos = nuevo.items().stream().map(PedidoNuevo.Item::productoId).distinct().count();
        if (distintos != nuevo.items().size()) {
            throw new ReglaDeNegocioException("Hay un producto repetido en el pedido");
        }

        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        long id = pedidos.insertar(nuevo.clienteId(), ahora);
        // Siempre en el mismo orden, para que dos pedidos simultáneos no se bloqueen entre sí.
        var items = nuevo.items().stream().sorted(Comparator.comparing(PedidoNuevo.Item::productoId)).toList();
        for (var item : items) {
            boolean alcanza = productos.descontarStock(item.productoId(), item.cantidad());
            var producto = productos.buscar(item.productoId())
                    .orElseThrow(() -> new NoEncontradoException("el producto", item.productoId()));
            if (!alcanza) {
                throw new ReglaDeNegocioException(
                        "No alcanza el stock de " + producto.nombre() + ": quedan " + producto.stock());
            }
            pedidos.insertarItem(id, producto.id(), item.cantidad(), producto.precio());
        }
        pedidos.registrarCambio(id, EstadoPedido.PENDIENTE, ahora);
        webhooks.avisar(id, EstadoPedido.PENDIENTE.name(), ahora);
        return ver(id);
    }

    @Transactional
    public PedidoDetalle cambiarEstado(long id, EstadoPedido nuevo) {
        if (nuevo == EstadoPedido.EN_REPARTO) {
            throw new ReglaDeNegocioException("Para despachar un pedido hay que incluirlo en un reparto");
        }
        // Al volver al depósito deja de pertenecer al reparto; al entregarse lo conserva.
        Long reparto = nuevo == EstadoPedido.ENTREGADO ? obtener(id).repartoId() : null;
        aplicar(id, nuevo, reparto);
        if (nuevo == EstadoPedido.CANCELADO) {
            pedidos.items(id).forEach(i -> productos.sumarStock(i.productoId(), i.cantidad()));
        }
        return ver(id);
    }

    @Transactional
    public void despachar(long id, long repartoId) {
        aplicar(id, EstadoPedido.EN_REPARTO, repartoId);
    }

    private void aplicar(long id, EstadoPedido nuevo, Long repartoId) {
        EstadoPedido actual = obtener(id).estado();
        if (!actual.puedePasarA(nuevo)) {
            throw new ReglaDeNegocioException("El pedido " + id + " está " + actual + " y no puede pasar a " + nuevo);
        }
        if (!pedidos.cambiarEstado(id, actual, nuevo, repartoId)) {
            throw new ReglaDeNegocioException("Otra persona cambió el pedido " + id + ". Volvé a cargarlo");
        }
        OffsetDateTime ahora = OffsetDateTime.now(reloj);
        pedidos.registrarCambio(id, nuevo, ahora);
        webhooks.avisar(id, nuevo.name(), ahora);
    }

    private PedidoResumen obtener(long id) {
        return pedidos.buscar(id).orElseThrow(() -> new NoEncontradoException("el pedido", id));
    }
}
