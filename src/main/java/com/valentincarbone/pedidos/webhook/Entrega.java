package com.valentincarbone.pedidos.webhook;

record Entrega(long id, String url, String secreto, String cuerpo, int intentos) {
}
