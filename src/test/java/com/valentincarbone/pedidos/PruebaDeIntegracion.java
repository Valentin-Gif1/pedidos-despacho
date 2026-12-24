package com.valentincarbone.pedidos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Levanta la aplicación completa con la base vacía antes de cada prueba. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PruebaDeIntegracion.Configuracion.class)
public abstract class PruebaDeIntegracion {

    @TestConfiguration
    static class Configuracion {
        @Bean
        @Primary
        RelojDePrueba relojDePrueba() {
            return new RelojDePrueba();
        }
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcClient jdbc;
    @Autowired
    protected RelojDePrueba reloj;
    @Autowired
    private JsonMapper json;

    @BeforeEach
    void vaciarBase() {
        for (String tabla : new String[] {"webhook_entregas", "webhooks", "pedido_historial", "pedido_items",
                "pedidos", "repartos", "productos", "clientes"}) {
            jdbc.sql("DELETE FROM " + tabla).update();
        }
    }

    protected ResultActions enviar(String ruta, String cuerpo) throws Exception {
        return mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    protected JsonNode leer(String ruta) throws Exception {
        return json.readTree(mvc.perform(get(ruta)).andReturn().getResponse().getContentAsString());
    }

    protected long crear(String ruta, String cuerpo) throws Exception {
        var respuesta = enviar(ruta, cuerpo).andReturn().getResponse();
        if (respuesta.getStatus() != 201) {
            throw new AssertionError(respuesta.getStatus() + " " + respuesta.getContentAsString());
        }
        JsonNode nodo = json.readTree(respuesta.getContentAsString());
        return (nodo.has("pedido") ? nodo.get("pedido") : nodo).get("id").asLong();
    }

    protected long cliente(String nombre) throws Exception {
        return crear("/api/clientes", """
                {"nombre": "%s", "direccion": "Calle 1", "localidad": "San Martín"}""".formatted(nombre));
    }

    protected long producto(String codigo, String precio, int stock) throws Exception {
        return crear("/api/productos", """
                {"codigo": "%s", "nombre": "Producto %s", "precio": %s, "stock": %d}"""
                .formatted(codigo, codigo, precio, stock));
    }

    protected String cuerpoPedido(long cliente, long producto, int cantidad) {
        return """
                {"clienteId": %d, "items": [{"productoId": %d, "cantidad": %d}]}"""
                .formatted(cliente, producto, cantidad);
    }

    protected ResultActions pasarA(long pedido, String estado) throws Exception {
        return enviar("/api/pedidos/" + pedido + "/estado", "{\"estado\": \"" + estado + "\"}");
    }

    protected int stock(long producto) {
        return jdbc.sql("SELECT stock FROM productos WHERE id = :id").param("id", producto)
                .query(Integer.class).single();
    }
}
