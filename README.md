# Pedidos y despacho

Sistema para una distribuidora: recibe pedidos, descuenta stock, arma los repartos y avisa a otros sistemas cada vez que un pedido cambia de estado. Tiene una API REST en Java, una base SQL y una pantalla web.

![Listado de pedidos](capturas/pedidos.png)

## Qué hace

- **Pedidos:** alta con varios productos, control de stock, historial de estados y cancelación con devolución de stock.
- **Repartos:** agrupan pedidos preparados con chofer y vehículo. Si algo no se pudo entregar, vuelve al depósito.
- **Reportes:** ventas por producto y por cliente, stock bajo y demora promedio de entrega.
- **Webhooks:** aviso firmado a otros sistemas, con reintentos.

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE
    PENDIENTE --> PREPARADO
    PENDIENTE --> CANCELADO
    PREPARADO --> EN_REPARTO
    PREPARADO --> CANCELADO
    EN_REPARTO --> ENTREGADO
    EN_REPARTO --> PREPARADO
```

## Tecnologías

Java 21, Spring Boot 4, SQL escrito a mano con `JdbcClient`, Flyway, H2 y PostgreSQL, JUnit 5. La pantalla usa HTML, CSS y JavaScript sin frameworks.

## Cómo ejecutarlo

Hace falta Java 21. En Windows:

```
mvnw.cmd spring-boot:run
```

En Linux o Mac: `sh mvnw spring-boot:run`. Después abrí `http://localhost:8080`. Los datos quedan en la carpeta `datos`.

- **Demo sin servidor de datos:** `http://localhost:8080/?demo`. Funciona en la memoria del navegador y no guarda nada. Repite las reglas en JavaScript, no usa la API.
- **Con PostgreSQL:** creá una base `pedidos`, definí `DB_USER`, `DB_PASSWORD` y, si hace falta, `DB_URL`, y ejecutá con el perfil `postgres`.
- **Pruebas:** `mvnw.cmd test`.

## API

| Método y ruta | Qué hace |
|---|---|
| `GET`, `POST` `/api/clientes` | Lista y crea clientes |
| `GET`, `POST` `/api/productos` | Lista y crea productos |
| `POST /api/productos/{id}/ingresos` | Suma stock |
| `GET /api/pedidos?estado=&limite=&desde=` | Lista pedidos |
| `GET /api/pedidos/{id}` | Detalle, productos e historial |
| `POST /api/pedidos` | Crea un pedido y descuenta stock |
| `POST /api/pedidos/{id}/estado` | Cambia el estado |
| `GET`, `POST` `/api/repartos` | Lista y arma repartos |
| `GET /api/reportes/productos`, `/clientes`, `/stock-bajo`, `/demora` | Reportes |
| `GET`, `POST` `/api/webhooks`, `DELETE /api/webhooks/{id}` | Administra los avisos |

Ejemplo para crear un pedido:

```json
{ "clienteId": 1, "items": [{ "productoId": 1, "cantidad": 2 }] }
```

Los errores usan 400 (datos mal cargados), 404 (no existe) o 409 (una regla no lo permite), con el motivo en `detail`.

## Decisiones de diseño

- **Stock:** se descuenta con `UPDATE ... WHERE stock >= cantidad`, en una sola sentencia. Dos pedidos simultáneos no pueden vender la misma unidad; hay una prueba con 20 pedidos en paralelo.
- **Transacciones:** si falla un producto, no se guarda nada del pedido.
- **Precios:** cada renglón guarda el precio del momento. El total se calcula y no se almacena.
- **Webhooks:** el aviso se guarda en la misma transacción que el cambio y se envía después, hasta 5 veces. Lleva una firma HMAC-SHA256 en `X-Firma` y un número en `X-Entrega` para descartar repetidos.

## Límites

- No tiene inicio de sesión. Por eso escucha solo en la computadora donde corre y no está listo para publicarse en internet.
- El envío de webhooks está pensado para una sola instancia de la aplicación.
