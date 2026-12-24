package com.valentincarbone.pedidos.reparto;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class RepartoRepositorio {

    private final JdbcClient jdbc;

    public RepartoRepositorio(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** LEFT JOIN: un reparto sigue apareciendo aunque todos sus pedidos hayan vuelto al depósito. */
    public List<Reparto> listar() {
        return jdbc.sql("""
                SELECT r.id, r.fecha, r.chofer, r.vehiculo,
                       COUNT(p.id) AS pedidos,
                       COUNT(CASE WHEN p.estado = 'ENTREGADO' THEN 1 END) AS entregados
                FROM repartos r
                LEFT JOIN pedidos p ON p.reparto_id = r.id
                GROUP BY r.id, r.fecha, r.chofer, r.vehiculo
                ORDER BY r.fecha DESC, r.id DESC
                """).query(Reparto.class).list();
    }

    public long insertar(RepartoNuevo r) {
        var clave = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO repartos (fecha, chofer, vehiculo) VALUES (:fecha, :chofer, :vehiculo)")
                .param("fecha", r.fecha()).param("chofer", r.chofer()).param("vehiculo", r.vehiculo())
                .update(clave, "id");
        return clave.getKeyAs(Long.class);
    }
}
