package com.valentincarbone.pedidos.reporte;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Consultas de solo lectura. No tienen reglas de negocio, por eso no pasan por un servicio. */
@RestController
@RequestMapping("/api/reportes")
class ReporteControlador {

    record VentaPorProducto(String codigo, String producto, long unidades, BigDecimal facturado) {
    }

    record VentaPorCliente(String cliente, long pedidos, BigDecimal facturado) {
    }

    record StockBajo(String codigo, String producto, int stock) {
    }

    record DemoraDeEntrega(long entregados, BigDecimal horasPromedio) {
    }

    private final JdbcClient jdbc;

    ReporteControlador(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Solo cuenta lo entregado. */
    @GetMapping("/productos")
    List<VentaPorProducto> porProducto() {
        return jdbc.sql("""
                SELECT pr.codigo, pr.nombre AS producto,
                       SUM(i.cantidad) AS unidades,
                       SUM(i.cantidad * i.precio_unitario) AS facturado
                FROM pedido_items i
                JOIN pedidos p ON p.id = i.pedido_id
                JOIN productos pr ON pr.id = i.producto_id
                WHERE p.estado = 'ENTREGADO'
                GROUP BY pr.id, pr.codigo, pr.nombre
                ORDER BY facturado DESC, pr.codigo
                """).query(VentaPorProducto.class).list();
    }

    /**
     * Incluye a los clientes que todavía no compraron. Por eso el estado se filtra en el ON:
     * en el WHERE descartaría las filas sin pedidos.
     */
    @GetMapping("/clientes")
    List<VentaPorCliente> porCliente() {
        return jdbc.sql("""
                SELECT c.nombre AS cliente,
                       COUNT(DISTINCT p.id) AS pedidos,
                       COALESCE(SUM(i.cantidad * i.precio_unitario), 0) AS facturado
                FROM clientes c
                LEFT JOIN pedidos p ON p.cliente_id = c.id AND p.estado = 'ENTREGADO'
                LEFT JOIN pedido_items i ON i.pedido_id = p.id
                GROUP BY c.id, c.nombre
                ORDER BY facturado DESC, c.nombre
                """).query(VentaPorCliente.class).list();
    }

    @GetMapping("/stock-bajo")
    List<StockBajo> stockBajo(@RequestParam(defaultValue = "5") int minimo) {
        return jdbc.sql("""
                SELECT codigo, nombre AS producto, stock FROM productos
                WHERE stock <= :minimo ORDER BY stock, codigo
                """).param("minimo", minimo).query(StockBajo.class).list();
    }

    /** Tiempo entre que se creó el pedido y se entregó. */
    @GetMapping("/demora")
    DemoraDeEntrega demora() {
        return jdbc.sql("""
                SELECT COUNT(*) AS entregados,
                       CAST(COALESCE(AVG(EXTRACT(EPOCH FROM (h.cambiado_en - p.creado_en))), 0) / 3600
                            AS NUMERIC(12, 2)) AS horas_promedio
                FROM pedidos p
                JOIN pedido_historial h ON h.pedido_id = p.id AND h.estado = 'ENTREGADO'
                """).query(DemoraDeEntrega.class).single();
    }
}
