package com.valentincarbone.pedidos.reparto;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/repartos")
class RepartoControlador {

    private final RepartoServicio servicio;

    RepartoControlador(RepartoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    List<Reparto> listar() {
        return servicio.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Reparto crear(@Valid @RequestBody RepartoNuevo nuevo) {
        return servicio.crear(nuevo);
    }
}
