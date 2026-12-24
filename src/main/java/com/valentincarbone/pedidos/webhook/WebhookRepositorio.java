package com.valentincarbone.pedidos.webhook;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class WebhookRepositorio {

    private final JdbcClient jdbc;

    WebhookRepositorio(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Webhook> listar() {
        return jdbc.sql("""
                SELECT w.id, w.url,
                       COUNT(CASE WHEN e.estado = 'ENVIADA' THEN 1 END) AS enviadas,
                       COUNT(CASE WHEN e.estado = 'PENDIENTE' THEN 1 END) AS pendientes,
                       COUNT(CASE WHEN e.estado = 'FALLIDA' THEN 1 END) AS fallidas
                FROM webhooks w
                LEFT JOIN webhook_entregas e ON e.webhook_id = w.id
                GROUP BY w.id, w.url
                ORDER BY w.id
                """).query(Webhook.class).list();
    }

    long insertar(WebhookNuevo w) {
        var clave = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO webhooks (url, secreto) VALUES (:url, :secreto)")
                .param("url", w.url()).param("secreto", w.secreto()).update(clave, "id");
        return clave.getKeyAs(Long.class);
    }

    boolean borrar(long id) {
        return jdbc.sql("DELETE FROM webhooks WHERE id = :id").param("id", id).update() == 1;
    }

    /** Deja un aviso pendiente para cada webhook registrado. */
    void encolar(String cuerpo, OffsetDateTime ahora) {
        jdbc.sql("""
                INSERT INTO webhook_entregas (webhook_id, cuerpo, estado, intentos, proximo_intento)
                SELECT id, CAST(:cuerpo AS VARCHAR(1000)), 'PENDIENTE', 0, CAST(:ahora AS TIMESTAMP WITH TIME ZONE)
                FROM webhooks
                """).param("cuerpo", cuerpo).param("ahora", ahora).update();
    }

    List<Entrega> paraEnviar(OffsetDateTime ahora, int limite) {
        return jdbc.sql("""
                SELECT e.id, w.url, w.secreto, e.cuerpo, e.intentos
                FROM webhook_entregas e
                JOIN webhooks w ON w.id = e.webhook_id
                WHERE e.estado = 'PENDIENTE' AND e.proximo_intento <= :ahora
                ORDER BY e.id LIMIT :limite
                """).param("ahora", ahora).param("limite", limite).query(Entrega.class).list();
    }

    void guardarResultado(long id, String estado, int intentos, OffsetDateTime proximo, String error) {
        jdbc.sql("""
                UPDATE webhook_entregas
                SET estado = :estado, intentos = :intentos, proximo_intento = :proximo,
                    ultimo_error = CAST(:error AS VARCHAR(200))
                WHERE id = :id
                """)
                .param("id", id).param("estado", estado).param("intentos", intentos)
                .param("proximo", proximo).param("error", error).update();
    }
}
