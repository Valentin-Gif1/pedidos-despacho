package com.valentincarbone.pedidos.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import com.valentincarbone.pedidos.PruebaDeIntegracion;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class WebhooksTest extends PruebaDeIntegracion {

    private static final String SECRETO = "secreto-de-prueba-1234";

    record Aviso(String cuerpo, String firma, String entrega) {
    }

    @Autowired
    private EnviadorDeWebhooks enviador;
    private final List<Aviso> recibidos = new CopyOnWriteArrayList<>();
    private volatile int respuesta = 200;
    private HttpServer receptor;

    @BeforeEach
    void levantarReceptor() throws Exception {
        receptor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        receptor.createContext("/", x -> {
            recibidos.add(new Aviso(new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
                    x.getRequestHeaders().getFirst("X-Firma"), x.getRequestHeaders().getFirst("X-Entrega")));
            x.sendResponseHeaders(respuesta, -1);
            x.close();
        });
        receptor.start();
        crear("/api/webhooks", """
                {"url": "http://127.0.0.1:%d/aviso", "secreto": "%s"}"""
                .formatted(receptor.getAddress().getPort(), SECRETO));
    }

    @AfterEach
    void apagarReceptor() {
        receptor.stop(0);
    }

    @Test
    void avisaConFirmaYNoRepiteLoEnviado() throws Exception {
        long pedido = crear("/api/pedidos", cuerpoPedido(cliente("Comercio A"), producto("A", "1", 1), 1));
        enviador.enviarPendientes();
        enviador.enviarPendientes();
        assertEquals(1, recibidos.size());
        Aviso aviso = recibidos.getFirst();
        assertTrue(aviso.cuerpo().contains("\"evento\":\"pedido.pendiente\""), aviso.cuerpo());
        assertTrue(aviso.cuerpo().contains("\"pedidoId\":" + pedido), aviso.cuerpo());
        assertEquals(Firma.calcular(SECRETO, aviso.cuerpo()), aviso.firma());
        assertEquals(1, leer("/api/webhooks").get(0).get("enviadas").asInt());
    }

    @Test
    void siElPedidoFallaNoQuedaAviso() throws Exception {
        enviar("/api/pedidos", cuerpoPedido(cliente("Comercio A"), producto("A", "1", 1), 2));
        enviador.enviarPendientes();
        assertTrue(recibidos.isEmpty());
        assertEquals(0, leer("/api/webhooks").get(0).get("pendientes").asInt());
    }

    @Test
    void reintentaConEsperaYDespuesAbandona() throws Exception {
        respuesta = 500;
        crear("/api/pedidos", cuerpoPedido(cliente("Comercio A"), producto("A", "1", 1), 1));
        enviador.enviarPendientes();
        enviador.enviarPendientes(); // todavía no pasó la espera
        assertEquals(1, recibidos.size());
        reloj.avanzar(Duration.ofSeconds(11));
        enviador.enviarPendientes();
        reloj.avanzar(Duration.ofSeconds(21));
        enviador.enviarPendientes();
        reloj.avanzar(Duration.ofHours(1));
        enviador.enviarPendientes();
        assertEquals(3, recibidos.size());
        assertEquals(recibidos.get(0).entrega(), recibidos.get(2).entrega());
        assertEquals(1, leer("/api/webhooks").get(0).get("fallidas").asInt());
    }

    @Test
    void laApiNoMuestraElSecreto() throws Exception {
        assertFalse(leer("/api/webhooks").toString().contains(SECRETO));
    }
}
