package com.valentincarbone.pedidos.error;

public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String que, long id) {
        super("No existe " + que + " " + id);
    }
}
