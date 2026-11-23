# Backend de Tienda Pokémon TCG

API REST con Spring Boot 3, Java 17+, Spring Data JPA, H2 y Swagger.
La base H2 se guarda en `data/tienda` junto a este proyecto; los primeros ocho productos
se cargan automáticamente si el catálogo está vacío.

## Ejecutar en Windows

Desde esta carpeta (el wrapper descarga Maven si hace falta):

```powershell
.\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080/api/v1`. La documentación Swagger está en
`http://localhost:8080/swagger-ui.html`; la consola H2 en `http://localhost:8080/h2-console`.
Para la consola H2 usa JDBC URL `jdbc:h2:file:./data/tienda`, usuario `sa` y contraseña vacía.

En otra terminal, desde la carpeta del frontend React (`Proyecto_TCG_react`):

```powershell
Copy-Item .env.example .env
npm install
npm run dev
```

## Endpoints

- `GET /api/v1/productos`, `GET /api/v1/productos/{id}`
- `POST /api/v1/productos`, `PUT /api/v1/productos/{id}`, `DELETE /api/v1/productos/{id}`
- `PUT /api/v1/productos/orden` con una lista ordenada de IDs
- `GET /api/v1/pedidos`, `GET /api/v1/pedidos/{id}`
- `POST /api/v1/pedidos`, `PUT /api/v1/pedidos/{id}`, `DELETE /api/v1/pedidos/{id}`

Un pedido incluye `nombre`, `email`, `direccion` y `lineas`, cada una con `productoId`
y `cantidad`. El servidor calcula los descuentos y totales, valida stock dentro de una
transacción y descuenta existencias solo cuando el pedido se guarda correctamente.
Al actualizar un pedido se recalcula el total y se ajusta el stock; al eliminarlo se
restituye el stock de los productos que aún existen.
Errores de validación devuelven 400, recursos inexistentes 404 y stock/orden conflictivos 409.

El pago sigue siendo una simulación del frontend: esta API registra pedidos y stock, pero
no integra una pasarela ni procesa tarjetas. Los endpoints administrativos no tienen
autenticación; esta implementación está pensada para desarrollo local y evaluación.
