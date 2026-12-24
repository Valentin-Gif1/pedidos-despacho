package com.valentincarbone.pedidos.error;

/** El pedido del usuario está bien escrito, pero una regla no lo permite (por ejemplo, falta stock). */
public class ReglaDeNegocioException extends RuntimeException {

    public ReglaDeNegocioException(String mensaje) {
        super(mensaje);
    }
}
