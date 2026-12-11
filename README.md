# MPAZ Ticket

Aplicación de la Escuela Escritora Marcela Paz para registrar y seguir solicitudes de mantención de infraestructura, mobiliario y tecnología. La entrega corresponde al EFT de DSY1105.

**Equipo:** Dael Espinoza y Martin Galaz. [Tablero del proyecto en Trello](https://trello.com/b/H9TneK1k/proyecto-moviles)

**Versión de entrega 4.1.** El cliente de cuentas espera hasta 150 segundos para la respuesta de Render. [APK firmado](entrega/MPAZ-Ticket-EFT.apk) · [Corrección del arranque](https://github.com/Level293/Sistema-tickets-evaluacion-3/issues/1)

## Funcionalidades y roles

| Rol | Acceso en Android |
| --- | --- |
| Solicitante | Crea reportes y consulta sus tickets. |
| Responsable | Consulta los propios y los asignados. Actualiza el progreso y comenta en los asignados. |
| Coordinador TI | Consulta la bandeja completa. Revisa, prioriza, asigna y cierra tickets. |
| Administrador | Gestiona la bandeja completa, elimina tickets y administra los roles del equipo. |

El registro pide la clave del equipo una vez. La primera cuenta que selecciona **Configurar la primera cuenta administradora** obtiene ese rol. El registro normal crea una cuenta solicitante. En **Perfil → Roles del equipo**, el administrador puede actualizar las cuentas de Neon. Cada usuario puede cambiar su nombre y generar un código de recuperación de un solo uso. El código permite cambiar la contraseña con conexión al servidor, sin depender de un servicio de correo.

## Abrir en Android Studio

1. Abre la carpeta que contiene `settings.gradle.kts`. Usa el JDK 25 de Android Studio para ejecutar Gradle e instala Android SDK 37.
2. Selecciona un emulador o teléfono con Android 13 (API 33) o superior y ejecuta el módulo `app`.
3. Abre la app, registra tu cuenta con la clave del equipo e inicia sesión. Si actualizaste desde una versión con cuentas solo locales, abre **Perfil → Guardar cuenta en Neon** y confirma tu contraseña. Si se desinstaló esa versión, registra la cuenta una vez en la nueva app con el mismo correo para volver a consultar sus tickets.
4. Abre **Tickets** y pulsa **Sincronizar**. Con una cuenta de Neon se usa la sesión del usuario. Tras reinstalar el APK, entra con el mismo correo y contraseña. El APK usa `https://mpaz-ticket-eft-003d.onrender.com/`.

### Arranque de respaldo en el laboratorio

Desde una PowerShell en la raíz del repositorio con el JDK de Android Studio configurado:

```powershell
.\gradlew.bat -p backend bootRun
```

En otra terminal, compila para el emulador. Esta compilación usa Spring Boot en el computador y H2 local.

```powershell
.\gradlew.bat :app:assembleDebug "-PmpazApiUrl=http://10.0.2.2:8080/"
```

Instala el APK de `app/build/outputs/apk/debug/`. El emulador utiliza `10.0.2.2` para llegar al computador. `127.0.0.1` dentro del emulador o teléfono apunta a ese propio dispositivo. Si sale un error de certificado de instalación incompatible, usa un emulador nuevo o instala en otro dispositivo de evaluación.

## Persistencia e integración

En Android, `TicketScreen` observa el `StateFlow` de `TicketsViewModel`. `TicketRepository` consulta y escribe en Room por medio de `TicketDAO`. `SincronizadorTickets` envía pendientes y después recupera el listado visible del servidor. Las migraciones de Room conservan las cuentas, los documentos y los tickets existentes de los esquemas 2, 3 y 4. El microservicio usa H2 para ejecución local y PostgreSQL de Neon en Render.

| Método | Ruta | Uso |
| --- | --- | --- |
| GET | `/api/health` | Estado del servicio y conexión a la base. |
| POST | `/api/cuentas/registro` y `/sesion` | Registro con invitación e inicio de sesión con correo y contraseña. |
| PUT | `/api/cuentas/perfil` y `/roles` | Guarda el perfil y asigna roles con permisos de administrador. |
| POST | `/api/cuentas/codigo` y `/recuperar` | Emite o consume un código de recuperación de un solo uso. |
| GET | `/api/tickets` | Bandeja y filtros opcionales por solicitante o responsable. |
| GET | `/api/tickets/{codigo}` y `/historial` | Detalle e historial. |
| POST | `/api/tickets` | Crea o reintenta un ticket por código. |
| PUT | `/api/tickets/{codigo}` | Actualiza un ticket. |
| DELETE | `/api/tickets/{codigo}` | Elimina un ticket. |
| GET | `https://api.open-meteo.com/v1/forecast` | Temperatura y condición actuales en la tarjeta de Inicio. |

Neon guarda las cuentas, los roles, las sesiones, los tickets y su historial. Spring Boot guarda hashes con sal de las contraseñas y hashes de los tokens de sesión. El APK envía el token como `Authorization: Bearer` por HTTPS. Room conserva un perfil local y permite trabajar con los datos descargados sin conexión. Los documentos seleccionados por el usuario siguen siendo locales. Para mantener la compatibilidad durante la actualización, los APK anteriores aún pueden sincronizar con la clave de equipo. Usa correos y fotografías ficticios en la evaluación.

**Recursos nativos.** En Documentos se puede tomar una foto con la cámara y seleccionar un PDF o Word con el selector del sistema. Para adjuntar una foto a un ticket se usa el selector de fotos de Android. La app usa concesiones de acceso a los archivos escogidos y el `FileProvider` para las fotos de cámara.

## Pruebas y APK firmado

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport
.\scripts\medir-cobertura.ps1
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat -p backend test
.\gradlew.bat :app:assembleRelease
```

JaCoCo genera su informe en `app/build/reports/coverage/test/debug/index.html`. Las pruebas de migración requieren un emulador o dispositivo.

La suite incluye pruebas de registro, inicio de sesión, recuperación, roles y sincronización. El ensayo de cuentas vuelve a iniciar sesión desde un cliente nuevo y comprueba que el servidor respete los permisos de cada rol. El script calcula la cobertura de los archivos de lógica de cuentas, tickets, validaciones y estado de la bandeja. Los resultados de la última revisión están en [la verificación de entrega](entrega/verificacion.txt).

La llave de firma se ubica en `keystore/mpaz-ticket-release.jks` en el entorno de entrega privada. Para recompilar el release, copia [la plantilla de firma](keystore/key.properties.example) como `keystore/key.properties` y completa las contraseñas en ese archivo local. Después ejecuta `assembleRelease`. El APK instalable y su huella están en [entrega](entrega/).

[Despliegue en Neon y Render](docs/DESPLIEGUE.md) · [Guion y ejercicios para la defensa](docs/DEFENSA.md) · [Planificación del equipo](docs/PLANIFICACION.md)
