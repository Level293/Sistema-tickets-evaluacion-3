# Despliegue del backend de MPAZ Ticket

1. Crea un proyecto PostgreSQL independiente en Neon en la región de Virginia, con una base para los tickets. En el diálogo **Connect**, utiliza el punto de conexión con pool.
2. En Render, crea un servicio web gratuito desde el repositorio del EFT. Selecciona Docker, la rama `main`, la raíz del repositorio y el Dockerfile `backend/Dockerfile`. El archivo `render.yaml` configura lo mismo si se usa un Blueprint. El nombre previsto es `mpaz-ticket-eft-003d`.
3. En **Environment** del servicio, ingresa las variables siguientes. Render configura el puerto y el contenedor activa el perfil `render`.

| Variable | Valor |
| --- | --- |
| `MPAZ_DATABASE_URL` | `jdbc:postgresql://HOST/NOMBRE_BASE?sslmode=require`, usando el host de Neon. |
| `MPAZ_DATABASE_USERNAME` | Usuario del proyecto Neon para MPAZ Ticket. |
| `MPAZ_DATABASE_PASSWORD` | Contraseña de ese usuario. |
| `MPAZ_ACCESS_KEY` | Clave aleatoria privada de al menos 24 caracteres para autorizar nuevos registros. Los APK anteriores también la usan al sincronizar. |

4. Comprueba que el estado de Render sea **Live** y abre `/api/health`. Debe responder HTTP 200 y `estado: ok`. El controlador consulta PostgreSQL antes de responder.
5. Registra una cuenta ficticia con la clave del equipo y entra con tu correo y contraseña. Crea un ticket, sincroniza y vuelve a consultarlo. Repite el inicio de sesión en una instalación limpia para comprobar que la cuenta y el ticket están en Neon. Si el nombre real del servicio cambia, compila el APK con `-PmpazApiUrl=https://NOMBRE.onrender.com/`.

El plan gratis de Render puede tardar en reactivarse tras estar inactivo. Antes de la defensa, visita `/api/health` y espera a que responda. La app puede iniciarse y abrir Room mientras el backend se reactiva. Desde el APK 4.1, el registro y el inicio de sesión esperan hasta 150 segundos de lectura para que el primer acceso tenga tiempo de completar el arranque.

## Datos y credenciales

JPA crea las tablas del servicio al iniciar. Los datos de un H2 antiguo quedan en su archivo local. Si el equipo decide trasladar registros reales, primero debe revisar qué datos y fotos puede compartir. Conserva en privado la contraseña de Neon, la clave de conexión y la llave de firma.
