package com.valentincarbone.pedidos.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteNuevo(
        @NotBlank @Size(max = 80) String nombre,
        @Size(max = 30) String telefono,
        @NotBlank @Size(max = 120) String direccion,
        @NotBlank @Size(max = 60) String localidad) {
}
