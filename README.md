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
`http://localhost:8080/swagger-ui.html`. La consola H2 permanece deshabilitada.

En ejecución local, la clave JWT se genera aleatoriamente al iniciar y los tokens
dejan de ser válidos al reiniciar. H2 Console permanece deshabilitada.
Para que los tokens sobrevivan reinicios, configura:

```powershell
$env:JWT_SECRET="<clave aleatoria de al menos 32 bytes>"
```

En producción, activa `SPRING_PROFILES_ACTIVE=prod` y configura `JWT_SECRET`;
la aplicación se negará a iniciar si falta o tiene menos de 32 bytes.
Si se configura una contraseña para H2, usa `H2_PASSWORD`.

Para crear las cuentas iniciales de forma controlada, activa el aprovisionamiento y
configura los seis valores `security.bootstrap.*` o sus variables equivalentes.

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
no integra una pasarela ni procesa tarjetas. Los endpoints administrativos requieren
autenticación y roles autorizados; los clientes solo pueden consultar sus propios pedidos.
