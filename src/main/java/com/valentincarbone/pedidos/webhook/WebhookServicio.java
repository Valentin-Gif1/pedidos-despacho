package com.valentincarbone.pedidos.webhook;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class WebhookServicio {

    private final WebhookRepositorio webhooks;
    private final JsonMapper json;

    WebhookServicio(WebhookRepositorio webhooks, JsonMapper json) {
        this.webhooks = webhooks;
        this.json = json;
    }

    /**
     * Guarda el aviso en la misma transacción que el cambio del pedido. Si el cambio se deshace,
     * el aviso también. El envío lo hace después {@link EnviadorDeWebhooks}.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void avisar(long pedidoId, String estado, OffsetDateTime cuando) {
        Map<String, Object> aviso = new LinkedHashMap<>();
        aviso.put("evento", "pedido." + estado.toLowerCase());
        aviso.put("pedidoId", pedidoId);
        aviso.put("fecha", cuando.toString());
        webhooks.encolar(json.writeValueAsString(aviso), cuando);
    }
}
