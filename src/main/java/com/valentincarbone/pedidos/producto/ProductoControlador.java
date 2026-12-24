package com.valentincarbone.pedidos.producto;

import com.valentincarbone.pedidos.error.NoEncontradoException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
class ProductoControlador {

    private final ProductoRepositorio productos;

    ProductoControlador(ProductoRepositorio productos) {
        this.productos = productos;
    }

    @GetMapping
    List<Producto> listar() {
        return productos.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Producto crear(@Valid @RequestBody ProductoNuevo nuevo) {
        return obtener(productos.insertar(nuevo));
    }

    @PostMapping("/{id}/ingresos")
    Producto ingresarStock(@PathVariable long id, @Valid @RequestBody IngresoDeStock ingreso) {
        productos.sumarStock(id, ingreso.cantidad());
        return obtener(id);
    }

    private Producto obtener(long id) {
        return productos.buscar(id).orElseThrow(() -> new NoEncontradoException("el producto", id));
    }
}
