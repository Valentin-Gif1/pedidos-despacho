package com.valentincarbone.pedidos.pedido;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.valentincarbone.pedidos.PruebaDeIntegracion;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PedidosTest extends PruebaDeIntegracion {

    @Test
    void crearDescuentaStockYCalculaElTotal() throws Exception {
        long c = cliente("Comercio A");
        long a = producto("A", "100.50", 10);
        long b = producto("B", "20", 5);
        enviar("/api/pedidos", """
                {"clienteId": %d, "items": [{"productoId": %d, "cantidad": 2}, {"productoId": %d, "cantidad": 3}]}"""
                .formatted(c, a, b))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pedido.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.pedido.unidades").value(5))
                .andExpect(jsonPath("$.pedido.total").value(261.0))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.historial.length()").value(1));
        assertEquals(8, stock(a));
        assertEquals(2, stock(b));
    }

    @Test
    void siUnProductoNoAlcanzaNoSeGuardaNada() throws Exception {
        long c = cliente("Comercio A");
        long a = producto("A", "100", 10);
        long b = producto("B", "20", 1);
        enviar("/api/pedidos", """
                {"clienteId": %d, "items": [{"productoId": %d, "cantidad": 2}, {"productoId": %d, "cantidad": 3}]}"""
                .formatted(c, a, b))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No alcanza el stock de Producto B: quedan 1"));
        assertEquals(10, stock(a));
        assertEquals(0, leer("/api/pedidos").size());
    }

    @Test
    void dosPedidosSimultaneosNoVendenLaMismaUnidad() throws Exception {
        long c = cliente("Comercio A");
        long p = producto("A", "100", 5);
        Callable<Integer> comprar = () -> enviar("/api/pedidos", cuerpoPedido(c, p, 1))
                .andReturn().getResponse().getStatus();
        try (var hilos = Executors.newFixedThreadPool(8)) {
            var respuestas = hilos.invokeAll(IntStream.range(0, 20).mapToObj(i -> comprar).toList());
            int creados = 0;
            for (var r : respuestas) {
                if (r.get() == 201) {
                    creados++;
                } else {
                    assertEquals(409, r.get());
                }
            }
            assertEquals(5, creados);
        }
        assertEquals(0, stock(p));
    }

    @Test
    void cancelarDevuelveElStockUnaSolaVez() throws Exception {
        long p = producto("A", "100", 5);
        long pedido = crear("/api/pedidos", cuerpoPedido(cliente("Comercio A"), p, 4));
        pasarA(pedido, "CANCELADO").andExpect(status().isOk());
        assertEquals(5, stock(p));
        pasarA(pedido, "CANCELADO").andExpect(status().isConflict());
        assertEquals(5, stock(p));
    }

    @Test
    void elPrecioDelPedidoNoCambiaSiCambiaElProducto() throws Exception {
        long p = producto("A", "100", 5);
        long pedido = crear("/api/pedidos", cuerpoPedido(cliente("Comercio A"), p, 1));
        jdbc.sql("UPDATE productos SET precio = 999").update();
        mvc.perform(get("/api/pedidos/" + pedido)).andExpect(jsonPath("$.pedido.total").value(100.0));
    }

    @Test
    void repartoCompletoHastaLaEntrega() throws Exception {
        long c = cliente("Comercio A");
        long p = producto("A", "100", 10);
        long uno = crear("/api/pedidos", cuerpoPedido(c, p, 1));
        long dos = crear("/api/pedidos", cuerpoPedido(c, p, 2));
        String reparto = """
                {"fecha": "2026-01-06", "chofer": "Chofer 1", "pedidoIds": [%d, %d]}""".formatted(uno, dos);

        pasarA(uno, "PREPARADO").andExpect(status().isOk());
        enviar("/api/repartos", reparto).andExpect(status().isConflict()); // el dos sigue pendiente
        assertEquals(0, leer("/api/repartos").size());
        assertEquals("PREPARADO", leer("/api/pedidos/" + uno).at("/pedido/estado").asString());

        pasarA(dos, "PREPARADO");
        enviar("/api/repartos", reparto).andExpect(status().isCreated());
        reloj.avanzar(Duration.ofHours(3));
        pasarA(uno, "ENTREGADO").andExpect(status().isOk());
        pasarA(dos, "PREPARADO").andExpect(status().isOk()) // no estaba el cliente: vuelve al depósito
                .andExpect(jsonPath("$.pedido.repartoId").isEmpty());

        var guardado = leer("/api/repartos").get(0);
        assertEquals(1, guardado.get("pedidos").asInt());
        assertEquals(1, guardado.get("entregados").asInt());
        assertEquals(4, leer("/api/pedidos/" + uno).get("historial").size());
        mvc.perform(get("/api/reportes/demora"))
                .andExpect(jsonPath("$.entregados").value(1))
                .andExpect(jsonPath("$.horasPromedio").value(3.0));
    }

    @Test
    void enRepartoSoloDesdeUnReparto() throws Exception {
        long pedido = crear("/api/pedidos", cuerpoPedido(cliente("Comercio A"), producto("A", "1", 1), 1));
        pasarA(pedido, "PREPARADO");
        pasarA(pedido, "EN_REPARTO").andExpect(status().isConflict());
    }

    @Test
    void reportesCuentanSoloLoEntregado() throws Exception {
        long a = cliente("Comercio A");
        cliente("Comercio B");
        long p = producto("A", "100", 10);
        long entregado = crear("/api/pedidos", cuerpoPedido(a, p, 2));
        crear("/api/pedidos", cuerpoPedido(a, p, 5));
        pasarA(entregado, "PREPARADO");
        enviar("/api/repartos", """
                {"fecha": "2026-01-06", "chofer": "Chofer 1", "pedidoIds": [%d]}""".formatted(entregado));
        pasarA(entregado, "ENTREGADO");

        mvc.perform(get("/api/reportes/productos"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].unidades").value(2))
                .andExpect(jsonPath("$[0].facturado").value(200.0));
        mvc.perform(get("/api/reportes/clientes"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].pedidos").value(1))
                .andExpect(jsonPath("$[1].cliente").value("Comercio B"))
                .andExpect(jsonPath("$[1].facturado").value(0));
        mvc.perform(get("/api/reportes/stock-bajo")).andExpect(jsonPath("$[0].stock").value(3));
    }

    @Test
    void listaFiltradaYPaginada() throws Exception {
        long c = cliente("Comercio A");
        long p = producto("A", "1", 10);
        long primero = crear("/api/pedidos", cuerpoPedido(c, p, 1));
        long ultimo = crear("/api/pedidos", cuerpoPedido(c, p, 1));
        pasarA(primero, "PREPARADO");
        assertEquals(primero, leer("/api/pedidos?estado=PREPARADO").get(0).get("id").asLong());
        assertEquals(1, leer("/api/pedidos?estado=PREPARADO").size());
        assertEquals(ultimo, leer("/api/pedidos?limite=1").get(0).get("id").asLong());
        assertEquals(primero, leer("/api/pedidos?limite=1&desde=1").get(0).get("id").asLong());
    }

    @Test
    void erroresConMensajeClaro() throws Exception {
        long c = cliente("Comercio A");
        long p = producto("A", "1", 10);
        enviar("/api/pedidos", cuerpoPedido(c, p, 0)).andExpect(status().isBadRequest());
        enviar("/api/pedidos", "{\"clienteId\": " + c + ", \"items\": []}").andExpect(status().isBadRequest());
        enviar("/api/pedidos", cuerpoPedido(c + 99, p, 1)).andExpect(status().isNotFound());
        enviar("/api/pedidos", cuerpoPedido(c, p + 99, 1)).andExpect(status().isNotFound());
        enviar("/api/pedidos", "{roto").andExpect(status().isBadRequest());
        enviar("/api/productos", "{\"codigo\": \"A\", \"nombre\": \"x\", \"precio\": 1, \"stock\": 1}")
                .andExpect(status().isConflict());
        enviar("/api/productos/" + (p + 99) + "/ingresos", "{\"cantidad\": 1}").andExpect(status().isNotFound());
        mvc.perform(get("/api/pedidos/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/pedidos?estado=OTRO")).andExpect(status().isBadRequest());
        assertTrue(leer("/api/pedidos").isEmpty());
    }
}
