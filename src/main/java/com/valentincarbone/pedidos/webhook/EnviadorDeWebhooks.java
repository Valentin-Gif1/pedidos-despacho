package com.valentincarbone.pedidos.webhook;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cada pocos segundos envía los avisos pendientes. Si uno falla, lo reintenta más tarde,
 * esperando el doble cada vez. Un aviso puede llegar repetido: X-Entrega sirve para detectarlo.
 */
@Component
class EnviadorDeWebhooks {

    private static final int POR_TANDA = 20;

    private final WebhookRepositorio webhooks;
    private final Clock reloj;
    private final int maxIntentos;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    EnviadorDeWebhooks(WebhookRepositorio webhooks, Clock reloj, @Value("${webhooks.max-intentos}") int maxIntentos) {
        this.webhooks = webhooks;
        this.reloj = reloj;
        this.maxIntentos = maxIntentos;
    }

    @Scheduled(fixedDelayString = "${webhooks.intervalo-ms}", initialDelayString = "${webhooks.intervalo-ms}")
    void enviarPendientes() throws InterruptedException {
        for (Entrega entrega : webhooks.paraEnviar(OffsetDateTime.now(reloj), POR_TANDA)) {
            String error = enviar(entrega);
            int intentos = entrega.intentos() + 1;
            OffsetDateTime ahora = OffsetDateTime.now(reloj);
            if (error == null) {
                webhooks.guardarResultado(entrega.id(), "ENVIADA", intentos, ahora, null);
            } else if (intentos >= maxIntentos) {
                webhooks.guardarResultado(entrega.id(), "FALLIDA", intentos, ahora, error);
            } else {
                var espera = Duration.ofSeconds(10L << (intentos - 1));
                webhooks.guardarResultado(entrega.id(), "PENDIENTE", intentos, ahora.plus(espera), error);
            }
        }
    }

    /** Devuelve null si salió bien, o el motivo del error. */
    private String enviar(Entrega entrega) throws InterruptedException {
        try {
            var pedido = HttpRequest.newBuilder(URI.create(entrega.url()))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .header("X-Entrega", String.valueOf(entrega.id()))
                    .header("X-Firma", Firma.calcular(entrega.secreto(), entrega.cuerpo()))
                    .POST(HttpRequest.BodyPublishers.ofString(entrega.cuerpo()))
                    .build();
            int codigo = http.send(pedido, HttpResponse.BodyHandlers.discarding()).statusCode();
            return codigo >= 200 && codigo < 300 ? null : "Respondió " + codigo;
        } catch (IOException | IllegalArgumentException e) {
            return e.getClass().getSimpleName();
        }
    }
}
