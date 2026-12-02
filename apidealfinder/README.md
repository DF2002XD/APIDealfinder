# API de DealFinder PC (Spring Boot)

Servidor propio de la aplicación Android DealFinder PC. Guarda los datos privados de la persona usuaria:
cuenta, sesiones, presupuestos, lista de deseos, compras y tiendas favoritas. También hace de intermediario con
[CheapShark](https://apidocs.cheapshark.com) para servir ofertas, fichas de juego y tiendas (ver "Ofertas").

## Resumen rápido

```text
MySQL -> API Spring Boot (puerto 8080) -> aplicación Android / clientes
                                      -> CheapShark
                                      -> Gmail SMTP (opcional)
```

La API ofrece Swagger/OpenAPI en `http://localhost:8080/swagger-ui/index.html` y el esquema JSON en
`http://localhost:8080/v3/api-docs`.

## Requisitos

- JDK 21.
- MySQL 8 instalado y en marcha (se recomienda MySQL Community Server; MariaDB/XAMPP no están probados).
- Conexión a internet para Maven y CheapShark.
- Maven no es necesario a nivel global: el proyecto incluye `mvnw` y `mvnw.cmd`.

## Configuración inicial de MySQL

1. Arranca el servicio de MySQL.
2. Abre MySQL Workbench o una consola y ejecuta el script incluido:

   ```powershell
   Get-Content .\database\crear-base-de-datos.sql | mysql -u root -p
   ```

   También se puede ejecutar desde MySQL Workbench con el botón de ejecutar todo. El script crea la base
   `dealfinder` y el usuario local `dealfinder` con contraseña `dealfinder`.

La API puede crear la base y las tablas automáticamente con
`createDatabaseIfNotExist=true` y `spring.jpa.hibernate.ddl-auto=update`. Las tablas principales son `usuario`,
`sesion`, `token_recuperacion`, `presupuesto`, `deseo`, `compra` y `tienda_favorita`.

Para vaciar los datos durante las pruebas:

```sql
DROP DATABASE dealfinder;
CREATE DATABASE dealfinder CHARACTER SET utf8mb4;
```

Al reiniciar la API, JPA volverá a crear las tablas.

## Configuración y variables

| Variable o propiedad | Valor predeterminado | Uso |
|---|---|---|
| `DB_USER` / `spring.datasource.username` | `root` | Usuario de MySQL |
| `DB_PASSWORD` / `spring.datasource.password` | vacío | Contraseña de MySQL |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/dealfinder?...` | Host, puerto y nombre de base |
| `JWT_SECRET` / `app.jwt.secreto` | secreto de desarrollo inseguro | Firma de los JWT; mínimo 32 caracteres |
| `GMAIL_USERNAME` | vacío | Cuenta remitente |
| `GMAIL_APP_PASSWORD` | vacío | Contraseña de aplicación de Gmail |
| `cheapshark.user-agent` | contacto de ejemplo | Nombre de la aplicación y correo real de contacto |

Los secretos no deben guardarse en `application.properties`. En desarrollo puedes exportarlos en la terminal antes
de arrancar.

### Windows PowerShell

```powershell
$env:DB_USER = "dealfinder"
$env:DB_PASSWORD = "dealfinder"
$env:JWT_SECRET = "cambia-esto-por-un-secreto-aleatorio-de-al-menos-32-caracteres"
.\mvnw.cmd spring-boot:run
```

Si MySQL usa `root` sin contraseña, no hace falta definir `DB_USER` ni `DB_PASSWORD`. Si está en otro puerto o
máquina, cambia `spring.datasource.url` en `application.properties`.

### Linux/macOS

```bash
export DB_USER=dealfinder
export DB_PASSWORD=dealfinder
export JWT_SECRET='cambia-esto-por-un-secreto-aleatorio-de-al-menos-32-caracteres'
./mvnw spring-boot:run
```

Para generar un secreto aleatorio con OpenSSL:

```bash
openssl rand -base64 32
```

En PowerShell, si OpenSSL no está disponible, el secreto puede generarse también con:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

## Puesta en marcha

1. Configura MySQL y las variables necesarias.
2. Arranca con:
   - Windows: `.\mvnw.cmd spring-boot:run`
   - Linux/macOS: `./mvnw spring-boot:run`
3. Espera a ver `Started ApidealfinderApplication`. La API escucha en `http://localhost:8080`.
4. Abre `http://localhost:8080/swagger-ui/index.html` para ver y probar los puntos finales desde el navegador.
5. También puedes usar `requests.http` con IntelliJ IDEA o Postman.

En VS Code con la extensión REST Client no se ejecutan los scripts `> {% %}` de `requests.http`; el `accessToken`
debe copiarse manualmente al siguiente bloque como `Authorization: Bearer <accessToken>`.

Para crear un JAR ejecutable:

```powershell
.\mvnw.cmd clean package
java -jar .\target\apidealfinder-0.0.1-SNAPSHOT.jar
```

Para empezar de cero durante las pruebas: `DROP DATABASE dealfinder;` desde el cliente de MySQL; al arrancar, la API vuelve a crear la base y las tablas.

### Versión de Spring Boot

El `pom.xml` usa `4.2.0-SNAPSHOT`, una versión en desarrollo que puede cambiar de un día para otro. Si Maven no la
resuelve o aparecen errores raros al compilar, cambiar la versión del `<parent>` a `4.2.0-RC1` (publicada en Maven
Central) o a la última estable de la serie 4.1.

## Puntos finales

| Método y ruta | Descripción | Sesión |
|---|---|---|
| POST /auth/registro, /api/auth/register | Alta; devuelve fichas y datos de la cuenta | No |
| POST /auth/login | Inicio de sesión; `mantenerSesion` fija la duración máxima de la sesión (30 días frente a 1) | No |
| POST /auth/refrescar | Rota las fichas de renovación sin ampliar la fecha límite de la sesión | No |
| POST /auth/logout | Revoca la ficha de renovación | No |
| POST /auth/recuperar | Envía un código de seis cifras (responde igual exista o no el correo) | No |
| POST /auth/restablecer | Fija la contraseña nueva con el código recibido por correo | No |
| GET, PUT /usuarios/me | Perfil: correo, moneda y avisos de ofertas | Sí |
| PUT /usuarios/me/contrasena | Cambio de contraseña | Sí |
| DELETE /usuarios/me | Elimina la cuenta y todos sus datos | Sí |
| GET, PUT /usuarios/me/tiendas | Tiendas favoritas (identificadores de CheapShark) | Sí |
| GET /presupuestos | Todos los presupuestos de la cuenta | Sí |
| GET /presupuestos/actual | Presupuesto vigente hoy, con gastado y saldo (404 `SIN_PRESUPUESTO` si no hay) | Sí |
| POST /presupuestos | Crea un presupuesto mensual o anual | Sí |
| PUT, DELETE /presupuestos/{id} | Edita (el importe debe superar lo gastado) o elimina. Si el presupuesto de este mes es heredado (`heredado = true`), editarlo crea el de este mes y deja intacto el original | Sí |
| GET /deseos, /api/wishlist | Lista de deseos | Sí |
| POST /deseos | Añade un juego a deseos; se puede enviar `thumbUrl` | Sí |
| POST /api/wishlist/toggle | Añade o quita un juego de deseos; devuelve `{ gameId, enDeseos }` | Sí |
| DELETE /deseos/{id} | Quita un juego de la lista por el id de la fila | Sí |
| DELETE /deseos/juego/{gameId} | Quita un juego de la lista por su `gameId` de CheapShark (404 `DESEO_NO_ENCONTRADO` si no está) | Sí |
| POST /compras | Marca como comprado: registra, descuenta del saldo y retira el deseo | Sí |
| GET /compras | Compras recientes (`?limite=10`) | Sí |
| GET /compras/resumen | Gasto de cada mes del año (`?anio=2026`) | Sí |
| GET /ofertas | Ofertas de CheapShark con filtros y paginación (ver "Ofertas") | Sí |
| GET /juegos/{gameId}, /api/deals/{gameId} | Ficha de un juego: mínimo histórico y precio en cada tienda | Sí |
| GET /tiendas | Tiendas activas, con nombre e imágenes | Sí |

Las peticiones con sesión llevan `Authorization: Bearer <accessToken>`. La ficha de acceso dura 15 minutos;
la aplicación la renueva con `/auth/refrescar`.

## Ofertas (CheapShark)

La aplicación no habla con CheapShark: pide todo a este servidor, que traduce los filtros, normaliza las respuestas
(CheapShark envía los números como texto) y guarda en memoria lo ya pedido. Hace falta sesión.

`GET /ofertas` admite estos parámetros, todos opcionales:

| Parámetro | Por defecto | Significado |
|---|---|---|
| `titulo` (`query` o `title` como alias) | | Texto que debe contener el título (hasta 100 caracteres) |
| `tiendas` (`storeIds` o `stores` como alias) | | Ids de tienda separados por comas, p. ej. `1,7`. Manda sobre `soloFavoritas` |
| `soloFavoritas` | `false` | Usa las tiendas favoritas de la persona (si no tiene, no filtra) |
| `precioMin` (`minPrice`) y `precioMax` (`maxPrice`) | | Rango de precio de oferta, en dólares, admite decimales |
| `soloGratis` (`freeOnly`) | `false` | Solo juegos a 0 |
| `soloEnOferta` (`onSale` como alias) | `false` | Solo los que están rebajados |
| `metacriticMin` (`metacritic`) | | Puntuación mínima, de 0 a 100 |
| `orden` (`sort`) | `MEJOR_OFERTA` | `MEJOR_OFERTA`, `MENOR_PRECIO`, `MAYOR_PRECIO`, `RECIENTES` o `MAYOR_DESCUENTO` |
| `sortBy` y `desc` | | Alias CheapShark: `DealRating`, `Price`, `Recent` o `Savings`; `desc` invierte el precio |
| `pagina` | `0` | Número de página, desde 0 |
| `tamanio` | `20` | Ofertas por página, de 1 a 60 |
| `unaPorJuego` | `true` | Si un juego está en varias tiendas, deja solo la mejor oferta |

La respuesta es `{ ofertas, pagina, tamanio, totalPaginas, hayMas, moneda }`. Cada oferta trae `dealId`, `gameId`,
`titulo`, `thumbUrl`, `tiendaId`, `tiendaNombre`, `precioOferta`, `precioNormal`, `descuento` (porcentaje),
`metacritic`, `enOferta` y `enlace`. **El enlace debe usarse tal cual** para llevar a la persona a la tienda:
CheapShark exige que las visitas pasen por su redireccionamiento.

`GET /juegos/{gameId}` (alias Android `/api/deals/{gameId}`) devuelve `titulo`, `thumbUrl`, `minimoHistorico`,
`fechaMinimoHistorico`, `enDeseos` (si está en la lista de la persona), `moneda` y `ofertas` (una por tienda, de la
más barata a la más cara). `GET /tiendas` devuelve
`id`, `nombre`, `logoUrl`, `iconoUrl` y `bannerUrl`; los `id` son los mismos de las tiendas favoritas.

Cosas que conviene saber:

- **Límite de peticiones.** CheapShark limita las peticiones por dirección y aquí salen todas de la misma, así que
  las respuestas se guardan en memoria 5 minutos (`cheapshark.cache-segundos`; las tiendas, 1 hora). Si aun así se
  supera el límite, la API responde 503 `PROVEEDOR_LIMITADO`; si CheapShark no responde, 502 `PROVEEDOR_NO_DISPONIBLE`.
  La caché es por instancia: con varias copias del servidor cada una pide por su cuenta.
- **Identificación.** CheapShark pide un `User-Agent` que identifique la aplicación: poner un nombre y un contacto
  reales en `cheapshark.user-agent`.
- **Moneda.** Los precios siempre son en dólares (`moneda: "USD"`). La conversión a la moneda de la persona no se hace aquí.
- **Precios con decimales.** CheapShark solo filtra por precios enteros (y desde 50 no limita). Se le pide un margen
  y el resto se ajusta aquí, sobre la página recibida: con `precioMax` mayor de 50, o con decimales, una página puede
  venir con menos ofertas de las pedidas.
- **Pendiente de comprobar:** el sentido del orden. En `OrdenOfertas` se asume que `desc=0` da lo mejor primero en
  `DealRating`, `Savings` y `Recent`, y de menor a mayor en `Price`. No se ha podido probar contra CheapShark;
  conviene lanzar las peticiones de `requests.http` y, si algún orden sale al revés, cambiar el booleano de esa constante.

## Errores

Todos los errores tienen la forma `{ "codigo": "...", "mensaje": "...", "detalles": { ... } }`.
Códigos principales: `VALIDACION`, `CREDENCIALES_INVALIDAS`, `SESION_NO_VALIDA`, `CORREO_EN_USO`,
`USUARIO_EN_USO`, `TOKEN_NO_VALIDO`, `SIN_PRESUPUESTO`, `PRESUPUESTO_DUPLICADO`, `IMPORTE_MENOR_GASTADO`,
`EXCEDE_PRESUPUESTO`, `DESEO_DUPLICADO`, `DESEO_NO_ENCONTRADO`, `JUEGO_NO_ENCONTRADO`, `PROVEEDOR_LIMITADO`,
`PROVEEDOR_NO_DISPONIBLE`.

## Seguridad

- Contraseñas con BCrypt; nunca se guardan en claro.
- Fichas de acceso JWT (HS256) de corta duración; fichas de renovación opacas, de un solo uso y guardadas solo como huella SHA-256.
- Recuperación de contraseña: código de seis cifras, almacenado con BCrypt, de un solo uso, caduca a los 10 minutos y se bloquea tras cinco intentos incorrectos; al usarlo se cierran todas las sesiones.
- En desarrollo, sin servidor de correo, el código se escribe en el log
  (`app.recuperacion.registrar-codigo-en-log`). En producción debe ser `false` y configurarse `spring.mail.*`.

### Correo SMTP con Gmail

El perfil `gmail` configura `smtp.gmail.com` con STARTTLS y desactiva el registro del código de recuperación.
Para usarlo:

1. Activa la verificación en dos pasos de la cuenta Google y crea una contraseña de aplicación.
2. Exporta el remitente y la contraseña de aplicación como variables de entorno:

   ```powershell
   $env:GMAIL_USERNAME = "tu-cuenta@gmail.com"
   $env:GMAIL_APP_PASSWORD = "tu-contraseña-de-aplicación-sin-espacios"
   $env:JWT_SECRET = "un-secreto-diferente-de-al-menos-32-caracteres"
   .\mvnw.cmd spring-boot:run -- --spring.profiles.active=gmail
   ```

   También puedes completar `GMAIL_USERNAME` y `GMAIL_APP_PASSWORD` en
   `src/main/resources/application-gmail-local.properties`. Ese archivo está excluido del control de versiones,
   pero las variables de entorno son preferibles en equipos compartidos o servidores.
3. Activa el perfil `gmail` en la configuración de ejecución de Spring Boot (por ejemplo, con el argumento
   `--spring.profiles.active=gmail`) y reinicia.

Usa la contraseña de aplicación, no la contraseña normal de Google. Sin el perfil `gmail`, se mantiene el modo de
desarrollo actual y el código de recuperación se escribe en el log.

> Si ya existe una contraseña de aplicación real en una copia anterior del archivo local, revócala en la consola
> de Google y crea una nueva. No incluyas contraseñas ni secretos en el repositorio.

## Pruebas

`./mvnw test` ejecuta las pruebas unitarias de las fichas, de la edición de presupuestos y de las ofertas (no necesitan base de datos ni red). La prueba de arranque
completo está desactivada hasta que haya una base de datos de pruebas.
