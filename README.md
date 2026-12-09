# MPAZ Ticket

Aplicación de la Escuela Escritora Marcela Paz para registrar y seguir solicitudes de mantención de infraestructura, mobiliario y tecnología. La entrega corresponde al EFT de DSY1105. Los integrantes deben añadir sus nombres completos, número de equipo y enlace al tablero Trello compartido antes de entregar.

## Funcionalidades y roles

| Rol | Acceso en Android |
| --- | --- |
| Solicitante | Crea reportes y consulta sus tickets. |
| Responsable | Consulta los propios y los asignados. Actualiza el progreso y comenta en los asignados. |
| Coordinador TI | Consulta la bandeja completa. Revisa, prioriza, asigna y cierra tickets. |
| Administrador | Gestiona la bandeja completa, elimina tickets y administra los roles locales. |

La primera cuenta de una instalación queda como administrador de la demo. Las cuentas siguientes se registran como solicitante. En **Perfil → Roles del equipo**, el administrador puede actualizar cuentas registradas en el mismo equipo. Cada usuario puede cambiar su nombre y generar un código de recuperación de un solo uso desde su perfil. Ese código permite restablecer la contraseña sin correo ni conexión.

## Abrir en Android Studio

1. Abre la carpeta que contiene `settings.gradle.kts`. Usa el JDK 25 de Android Studio para ejecutar Gradle e instala Android SDK 37.
2. Selecciona un emulador o teléfono con Android 13 (API 33) o superior y ejecuta el módulo `app`.
3. Abre la app y registra la primera cuenta. La app puede iniciar, mostrar las cuentas locales y guardar tickets en Room sin esperar a la API.
4. En **Perfil → Conexión a Render**, ingresa la clave de conexión del equipo para sincronizar. Abre **Tickets** y pulsa **Sincronizar**. El APK de entrega usa `https://mpaz-ticket-eft-003d.onrender.com/`.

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
| GET | `/api/tickets` | Bandeja y filtros opcionales por solicitante o responsable. |
| GET | `/api/tickets/{codigo}` y `/historial` | Detalle e historial. |
| POST | `/api/tickets` | Crea o reintenta un ticket por código. |
| PUT | `/api/tickets/{codigo}` | Actualiza un ticket. |
| DELETE | `/api/tickets/{codigo}` | Elimina un ticket. |
| GET | `https://api.open-meteo.com/v1/forecast` | Temperatura y condición actuales en la tarjeta de Inicio. |

La clave de equipo viaja en `X-MPAZ-Access` por HTTPS al backend propio. Las cuentas y los permisos individuales de esta demo se almacenan en Room. Neon guarda tickets y movimientos. Usa usuarios, correos y fotografías ficticios en la evaluación.

**Recursos nativos.** En Documentos se puede tomar una foto con la cámara y seleccionar un PDF o Word con el selector del sistema. Para adjuntar una foto a un ticket se usa el selector de fotos de Android. La app usa concesiones de acceso a los archivos escogidos y el `FileProvider` para las fotos de cámara.

## Pruebas y APK firmado

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat -p backend test
.\gradlew.bat :app:assembleRelease
```

JaCoCo genera su informe en `app/build/reports/coverage/test/debug/index.html`. Las pruebas de migración requieren un emulador o dispositivo.

En esta revisión pasaron 41 pruebas unitarias de Android, 3 instrumentadas en Android 15 y 6 del backend. JaCoCo midió **82,9 % de instrucciones** (2550 de 3076) en los módulos de lógica evaluados. Se incluyeron `Validators`, `Claves`, `RolUsuario`, `CuentasRepository`, `TicketRepository`, `SincronizadorTickets` y `TicketsViewModel`.

El release usa `keystore/key.properties` con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. La llave privada está en `keystore/mpaz-ticket-release.jks` en el entorno de firma. Solicita al integrante responsable esos archivos por una vía privada para volver a firmar. El APK instalable y su huella se entregan en [entrega](entrega/).

[Despliegue en Neon y Render](docs/DESPLIEGUE.md) · [Guion y ejercicios para la defensa](docs/DEFENSA.md) · [Planificación del equipo](docs/PLANIFICACION.md)
