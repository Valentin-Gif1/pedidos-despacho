package com.valentincarbone.pedidos.producto;

import java.math.BigDecimal;

public record Producto(long id, String codigo, String nombre, BigDecimal precio, int stock) {
}
