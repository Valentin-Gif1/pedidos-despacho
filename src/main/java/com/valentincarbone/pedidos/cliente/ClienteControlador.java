package com.valentincarbone.pedidos.cliente;

import com.valentincarbone.pedidos.error.NoEncontradoException;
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
@RequestMapping("/api/clientes")
class ClienteControlador {

    private final ClienteRepositorio clientes;

    ClienteControlador(ClienteRepositorio clientes) {
        this.clientes = clientes;
    }

    @GetMapping
    List<Cliente> listar() {
        return clientes.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Cliente crear(@Valid @RequestBody ClienteNuevo nuevo) {
        long id = clientes.insertar(nuevo);
        return clientes.buscar(id).orElseThrow(() -> new NoEncontradoException("el cliente", id));
    }
}
