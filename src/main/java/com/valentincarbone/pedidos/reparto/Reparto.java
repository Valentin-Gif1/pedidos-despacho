package com.valentincarbone.pedidos.reparto;

import java.time.LocalDate;

public record Reparto(long id, LocalDate fecha, String chofer, String vehiculo, int pedidos, int entregados) {
}
