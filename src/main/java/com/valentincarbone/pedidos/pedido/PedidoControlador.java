package com.valentincarbone.pedidos.pedido;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
class PedidoControlador {

    private final PedidoServicio servicio;

    PedidoControlador(PedidoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    List<PedidoResumen> listar(@RequestParam(required = false) EstadoPedido estado,
                               @RequestParam(defaultValue = "50") int limite,
                               @RequestParam(defaultValue = "0") int desde) {
        return servicio.listar(estado, Math.clamp(limite, 1, 200), Math.max(desde, 0));
    }

    @GetMapping("/{id}")
    PedidoDetalle ver(@PathVariable long id) {
        return servicio.ver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PedidoDetalle crear(@Valid @RequestBody PedidoNuevo nuevo) {
        return servicio.crear(nuevo);
    }

    @PostMapping("/{id}/estado")
    PedidoDetalle cambiarEstado(@PathVariable long id, @Valid @RequestBody CambioDeEstado cambio) {
        return servicio.cambiarEstado(id, cambio.estado());
    }
}
