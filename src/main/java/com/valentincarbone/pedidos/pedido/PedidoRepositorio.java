package com.valentincarbone.pedidos.pedido;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class PedidoRepositorio {

    /** El total no se guarda: se calcula con los renglones, para que nunca quede desactualizado. */
    private static final String RESUMEN = """
            SELECT p.id, c.nombre AS cliente, c.localidad, p.estado, p.creado_en, p.reparto_id,
                   SUM(i.cantidad) AS unidades,
                   SUM(i.cantidad * i.precio_unitario) AS total
            FROM pedidos p
            JOIN clientes c ON c.id = p.cliente_id
            JOIN pedido_items i ON i.pedido_id = p.id
            """;
    private static final String AGRUPADO =
            " GROUP BY p.id, c.nombre, c.localidad, p.estado, p.creado_en, p.reparto_id ";

    private final JdbcClient jdbc;

    public PedidoRepositorio(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<PedidoResumen> listar(EstadoPedido estado, int limite, int desde) {
        String filtro = estado == null ? "" : "WHERE p.estado = :estado";
        var consulta = jdbc.sql(RESUMEN + filtro + AGRUPADO + "ORDER BY p.id DESC LIMIT :limite OFFSET :desde")
                .param("limite", limite).param("desde", desde);
        if (estado != null) {
            consulta = consulta.param("estado", estado.name());
        }
        return consulta.query(PedidoResumen.class).list();
    }

    public Optional<PedidoResumen> buscar(long id) {
        return jdbc.sql(RESUMEN + "WHERE p.id = :id" + AGRUPADO)
                .param("id", id).query(PedidoResumen.class).optional();
    }

    public List<PedidoDetalle.Item> items(long pedidoId) {
        return jdbc.sql("""
                SELECT i.producto_id, pr.nombre AS producto, i.cantidad, i.precio_unitario,
                       i.cantidad * i.precio_unitario AS subtotal
                FROM pedido_items i
                JOIN productos pr ON pr.id = i.producto_id
                WHERE i.pedido_id = :id
                ORDER BY i.producto_id
                """).param("id", pedidoId).query(PedidoDetalle.Item.class).list();
    }

    public List<PedidoDetalle.Cambio> historial(long pedidoId) {
        return jdbc.sql("SELECT estado, cambiado_en FROM pedido_historial WHERE pedido_id = :id ORDER BY id")
                .param("id", pedidoId).query(PedidoDetalle.Cambio.class).list();
    }

    public long insertar(long clienteId, OffsetDateTime ahora) {
        var clave = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO pedidos (cliente_id, estado, creado_en) VALUES (:cliente, 'PENDIENTE', :ahora)")
                .param("cliente", clienteId).param("ahora", ahora).update(clave, "id");
        return clave.getKeyAs(Long.class);
    }

    public void insertarItem(long pedidoId, long productoId, int cantidad, BigDecimal precio) {
        jdbc.sql("""
                INSERT INTO pedido_items (pedido_id, producto_id, cantidad, precio_unitario)
                VALUES (:pedido, :producto, :cantidad, :precio)
                """)
                .param("pedido", pedidoId).param("producto", productoId)
                .param("cantidad", cantidad).param("precio", precio).update();
    }

    /** Cambia el estado solo si nadie lo cambió antes. Devuelve false si ya no estaba en "actual". */
    public boolean cambiarEstado(long id, EstadoPedido actual, EstadoPedido nuevo, Long repartoId) {
        return jdbc.sql("""
                UPDATE pedidos SET estado = :nuevo, reparto_id = CAST(:reparto AS BIGINT)
                WHERE id = :id AND estado = :actual
                """)
                .param("id", id).param("actual", actual.name())
                .param("nuevo", nuevo.name()).param("reparto", repartoId).update() == 1;
    }

    public void registrarCambio(long pedidoId, EstadoPedido estado, OffsetDateTime ahora) {
        jdbc.sql("INSERT INTO pedido_historial (pedido_id, estado, cambiado_en) VALUES (:pedido, :estado, :ahora)")
                .param("pedido", pedidoId).param("estado", estado.name()).param("ahora", ahora).update();
    }
}
