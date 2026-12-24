package com.valentincarbone.pedidos.webhook;

/** No incluye el secreto: una vez guardado, la API no lo vuelve a mostrar. */
public record Webhook(long id, String url, int enviadas, int pendientes, int fallidas) {
}
