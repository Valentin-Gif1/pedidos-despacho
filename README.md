# Pedidos y despacho

Sistema de gestión para una distribuidora. Registra pedidos, controla el stock, organiza los repartos y notifica a otros sistemas cada cambio de estado. Incluye una API REST en Java, una base SQL y una interfaz web.

![Listado de pedidos](capturas/pedidos.png)

## Funcionalidades

- **Pedidos:** alta con varios productos, control de stock, historial de estados y cancelación con devolución de stock.
- **Repartos:** agrupan pedidos preparados con chofer y vehículo. Los pedidos no entregados vuelven al depósito.
- **Reportes:** ventas por producto y por cliente, stock bajo y demora promedio de entrega.
- **Webhooks:** notificaciones firmadas a otros sistemas, con reintentos.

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

Java 21, Spring Boot 4, SQL con `JdbcClient`, Flyway, H2 y PostgreSQL, JUnit 5. La interfaz utiliza HTML, CSS y JavaScript sin frameworks.

## Ejecución

Requiere Java 21. En Windows:

```
mvnw.cmd spring-boot:run
```

En Linux o Mac: `sh mvnw spring-boot:run`. La aplicación queda disponible en `http://localhost:8080` y los datos se guardan en la carpeta `datos`.

- **Demo:** `http://localhost:8080/?demo` funciona en la memoria del navegador y no guarda información. Reproduce las reglas en JavaScript, sin utilizar la API.
- **Con PostgreSQL:** crear una base `pedidos`, definir `DB_USER`, `DB_PASSWORD` y, si corresponde, `DB_URL`, y ejecutar con el perfil `postgres`.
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

Los errores usan 400 (datos inválidos), 404 (no existe) o 409 (una regla no lo permite), con el motivo en `detail`.

## Decisiones de diseño

- **Stock:** se descuenta con `UPDATE ... WHERE stock >= cantidad`, en una sola sentencia. Dos pedidos simultáneos no pueden vender la misma unidad; hay una prueba con 20 pedidos en paralelo.
- **Transacciones:** si falla un producto, no se guarda nada del pedido.
- **Precios:** cada renglón guarda el precio del momento. El total se calcula y no se almacena.
- **Webhooks:** el aviso se guarda en la misma transacción que el cambio y se envía después, hasta 5 veces. Lleva una firma HMAC-SHA256 en `X-Firma` y un número en `X-Entrega` para descartar repetidos.

## Alcance

- No incluye inicio de sesión, por lo que está pensado para uso local y no para publicarse en Internet.
- El envío de webhooks está pensado para una sola instancia de la aplicación.
