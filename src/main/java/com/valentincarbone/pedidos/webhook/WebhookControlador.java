package com.valentincarbone.pedidos.webhook;

import com.valentincarbone.pedidos.error.NoEncontradoException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhooks")
class WebhookControlador {

    private final WebhookRepositorio webhooks;

    WebhookControlador(WebhookRepositorio webhooks) {
        this.webhooks = webhooks;
    }

    @GetMapping
    List<Webhook> listar() {
        return webhooks.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Webhook crear(@Valid @RequestBody WebhookNuevo nuevo) {
        return new Webhook(webhooks.insertar(nuevo), nuevo.url(), 0, 0, 0);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void borrar(@PathVariable long id) {
        if (!webhooks.borrar(id)) {
            throw new NoEncontradoException("el webhook", id);
        }
    }
}
