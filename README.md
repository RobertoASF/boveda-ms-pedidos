# boveda-ms-pedidos

Microservicio de pedidos de Bóveda Mítica: checkout, costo de envío, pago simulado, seguimiento por estados y administración de pedidos. Puerto 8083, esquema Oracle `BOVEDA_PEDIDOS`.

Lo generé con `boveda-arquetipo` 1.0.0:

```bash
mvn archetype:generate -DarchetypeGroupId=cl.boveda -DarchetypeArtifactId=boveda-microservicio-archetype \
  -DarchetypeVersion=1.0.0 -DgroupId=cl.boveda -DartifactId=boveda-ms-pedidos -Dversion=1.0.0 \
  -Dpackage=cl.boveda.pedidos -DnombreServicio=pedidos -Dpuerto=8083 -Desquema=BOVEDA_PEDIDOS \
  -DinteractiveMode=false
```

## Endpoints

Todas las respuestas usan el formato `{exito, mensaje, datos, fecha}`.

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| POST | `/api/pedidos` | Autenticado | Crea el pedido desde el carrito y reserva el stock |
| GET | `/api/pedidos/mios` | Autenticado | Pedidos del usuario del token |
| GET | `/api/pedidos/{id}` | Dueño o ADMIN | Detalle con líneas, historial y estados siguientes |
| POST | `/api/pedidos/{id}/pago` | Dueño | Pago simulado de un pedido pendiente |
| POST | `/api/pedidos/{id}/cancelar` | Dueño o ADMIN | Cancela y devuelve el stock |
| GET | `/api/pedidos?estado=` | ADMIN | Todos los pedidos, con filtro opcional por estado |
| PATCH | `/api/pedidos/{id}/estado` | ADMIN | Avanza el estado con un comentario |
| GET | `/api/pedidos/resumen` | ADMIN | Cantidad y monto de pedidos por estado |

Swagger UI: `http://localhost:8083/swagger-ui.html`.

## Flujo de compra

1. El FrontEnd envía los productos y cantidades del carrito con los datos de entrega.
2. ms-pedidos llama a `/interno/productos/reservar` de ms-catalogo con `X-Clave-Interna`. El catálogo descuenta el stock y devuelve el nombre y el precio vigente de cada producto.
3. El pedido se guarda en estado PENDIENTE con esos precios. El navegador nunca define el precio.
4. Si el guardado falla después de reservar, el servicio devuelve el stock al catálogo.
5. El cliente confirma el pago simulado: el pedido pasa a PAGADO y recibe un comprobante `BM-000123-XXXX`. No se piden ni se guardan datos de tarjetas ni de otros medios de pago.
6. El administrador marca el pedido como ENVIADO y después ENTREGADO.

Si un producto no tiene stock suficiente, la respuesta es 409 con el mensaje del catálogo, por ejemplo "Stock insuficiente de Sobre El Reto: quedan 2 y pediste 5". Si el catálogo no responde, es 503.

## Estados

| Estado | Puede pasar a |
| --- | --- |
| PENDIENTE | PAGADO, CANCELADO |
| PAGADO | ENVIADO, CANCELADO |
| ENVIADO | ENTREGADO |
| ENTREGADO | (final) |
| CANCELADO | (final) |

El cliente solo puede cancelar mientras el pedido está PENDIENTE; el administrador también puede cancelar uno PAGADO. Cada cambio queda en `historial_estado` con autor, fecha y comentario.

## Envío

| Método | Costo | Dirección |
| --- | --- | --- |
| DESPACHO | $3.990, gratis desde $50.000 | Obligatoria (dirección, comuna y región) |
| RETIRO | Gratis | No se pide |

## Patrones

- State con enum (`EstadoPedido`): cada estado declara sus transiciones válidas.
- Strategy (`CalculoEnvio`, `DespachoDomicilio`, `RetiroEnTienda`, `TarifasEnvio`): cada método de entrega calcula su costo y define si pide dirección.
- Cliente HTTP con `RestClient` (`CatalogoCliente`) que traduce los errores del catálogo a respuestas propias.
- Instantánea de precios: el detalle guarda nombre y precio al momento de la compra.

## Base de datos

Ejecutar `db/01_esquema.sql` conectado como `BOVEDA_PEDIDOS`. Crea `pedidos`, `detalle_pedido` e `historial_estado`.

## Variables de entorno

| Variable | Uso |
| --- | --- |
| `PUERTO` | Puerto HTTP (8083) |
| `DB_URL` | URL JDBC con `TNS_ADMIN` apuntando al Wallet |
| `DB_USUARIO` | Usuario del esquema (`BOVEDA_PEDIDOS`) |
| `DB_CLAVE` | Clave del esquema |
| `JWT_SECRETO` | Secreto HS256 compartido con ms-usuarios |
| `CATALOGO_URL` | URL interna de ms-catalogo (`http://ms-catalogo:8082` en Docker) |
| `CLAVE_INTERNA` | Clave compartida con ms-catalogo |

## Pruebas y cobertura

```bash
mvn verify
```

Las pruebas cubren el flujo de compra con el catálogo simulado, la devolución de stock ante fallas, el pago simulado, las transiciones de estado, las estrategias de envío, el cliente HTTP contra un servidor simulado (`MockRestServiceServer`), los permisos por rol en los controladores y las consultas del repositorio con H2. JaCoCo falla el build bajo 80% de líneas.

```bash
mvn verify sonar:sonar -Dsonar.token=TU_TOKEN
```
