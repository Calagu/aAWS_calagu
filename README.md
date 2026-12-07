# aAWS + aJWT · API REST de biblioteca con usuarios y permisos en AWS EC2

**Carlos Larrea Guerrero** · usuario `calagu` · 2.º DAM · Acceso a Datos

Una API REST hecha con Spring Boot y una base de datos MySQL, desplegadas en una instancia EC2 de AWS (laboratorio **aAWS**). En la rama `ajwt` le he añadido **usuarios, login con JWT y permisos** (actividad **aJWT**).

Mi variante es la **1** (lista 5):

| | aAWS | aJWT |
|---|---|---|
| Regla | máximo **3 préstamos abiertos** por socio, **14 días** de préstamo | token de **30 minutos**, contraseña de **8 caracteres y algún dígito** |
| Informe | `GET /api/informes/mas-prestados?limite=n` | ahora es **público** (no pide token) |

## Cómo está montado

Todo vive en una sola instancia EC2 (`ad-calagu`, t3.small, Ubuntu):

- La **API** escucha en el puerto 8080 y está abierta solo desde mi IP.
- **MySQL** escucha solo en `127.0.0.1`. Para mirar la base de datos con DBeaver entro por un túnel SSH.
- El grupo de seguridad solo deja entrar por el 22 (SSH) y el 8080 (API). El 3306 no está abierto.
- MySQL y la API arrancan solos con el sistema (la API es un servicio de systemd).
- Copia de seguridad diaria de la base de datos, con retención de 7 días.
- IP elástica, para que la dirección no cambie al reiniciar.

## aJWT: usuarios, login y permisos

- **Contraseñas** con BCrypt (nunca en claro). Tabla `usuario` en `sql/05_usuarios_api.sql`.
- **Login** (`POST /api/auth/login`) devuelve un **JWT HS256** con `iss`, `sub` (email), `iat`, `exp`, `roles` y, para socios, `socioId`. La API no guarda sesiones.
- **Dos roles**: `SOCIO` y `BIBLIOTECARIO`. El registro siempre crea un `SOCIO` (el campo `rol` que mande el cliente se ignora) y el email tiene que ser el de un socio que ya existe. El bibliotecario lo crea la propia API al arrancar si no existe.
- **Permisos por función** (según el rol) y **por objeto** (un socio solo ve y crea lo suyo; el `socioId` sale siempre del token, nunca de la petición).
- Errores con el formato común: **401** sin token o token inválido (con `WWW-Authenticate: Bearer`) y **403** sin permiso. Todas las respuestas, también las de error, llevan `X-Alumno: calagu`.

| Quién | Qué puede hacer |
|---|---|
| Cualquiera (sin token) | `GET /api/estado`, `POST /api/auth/registro`, `POST /api/auth/login`, `GET /api/informes/mas-prestados`, `GET` de autores y libros |
| Usuario con sesión | `GET /api/auth/yo`; sus propios datos: `GET /api/socios/{id}` y `/prestamos`, `GET /api/prestamos/{id}`, `POST /api/prestamos` (solo a su nombre) |
| Bibliotecario | todo lo anterior sobre cualquier socio, más: alta, edición y baja de autores, libros y socios; `GET /api/socios`, `GET /api/prestamos` y devoluciones |

### Variables de entorno (los secretos no están en el código)

| Variable | Para qué |
|---|---|
| `BIBLIOTECA_JWT_SECRETO` | Clave de firma del token (mínimo 32 bytes). **Sin valor por defecto: si falta, la API no arranca.** |
| `BIBLIOTECA_JWT_MINUTOS` | Duración del token (30 por defecto, variante 1). Se cambia y se reinicia, sin recompilar. |
| `BIBLIOTECA_BIBLIOTECARIO_EMAIL` | Email de la cuenta del bibliotecario |
| `BIBLIOTECA_BIBLIOTECARIO_PASSWORD` | Contraseña del bibliotecario (la API guarda solo el hash) |

La plantilla está en `infra/biblioteca.env.plantilla`, sin ningún valor real.

## Qué hay en el repositorio

| Carpeta / archivo | Qué es |
|---|---|
| `biblioteca-api/` | El proyecto Spring Boot (Java 21, Maven) |
| `sql/` | Esquema, datos de prueba y usuarios (`05_usuarios_api.sql` es el de aJWT) |
| `infra/` | Scripts para preparar la instancia, el servicio, las copias y desplegar. `probar_seguridad.sh` (batería del profesor) y `probar_api.sh` (mis comprobaciones de la variante) |
| `memoria.pdf` | Memoria de aJWT: evidencias, decisiones y cuestiones |
| `REPOSITORIO.txt` | Enlace al repositorio, rama y acceso del profesor |

## Probarlo

Con la instancia encendida, desde la propia instancia (`infra/conectar.ps1`):

```
curl -s http://127.0.0.1:8080/api/estado
```

Las dos baterías de pruebas (necesitan `bash`, `curl` y `jq`; la contraseña del bibliotecario va en la variable `BIB_PASSWORD`):

```
BIB_EMAIL=bibliotecario@biblioteca.local bash ~/probar_seguridad.sh http://127.0.0.1:8080
BIB_EMAIL=bibliotecario@biblioteca.local bash ~/probar_api.sh http://127.0.0.1:8080
```

Resultado en mi instancia: **43 correctas, 0 fallidas** y **29 correctas, 0 fallidas**.

Para abrir el túnel hacia la base de datos, `infra/tunel.ps1` (después conecto DBeaver a `127.0.0.1:3307`).

## Lo que no está aquí (a propósito)

Ni la clave `.pem`, ni el archivo de entorno con las contraseñas y el secreto JWT, ni la carpeta `target/`. El historial de git tampoco los contiene.

## Notas

- Ubuntu 26.04 (con MySQL 8.4) en vez de la 24.04 que pedía el enunciado, con permiso del profesor.
- La API va por HTTP en el puerto 8080: en producción iría detrás de un proxy con TLS (lo explico en la memoria, cuestión 9.3).
- Usé un asistente de IA (Claude) como apoyo, como permite el profesor; está declarado en la memoria.
- Los detalles, las decisiones y los problemas que me fueron saliendo están en la memoria.
