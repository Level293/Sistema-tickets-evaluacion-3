# Defensa de MPAZ Ticket

Practica este recorrido antes de la evaluación para poder realizarlo y explicarlo por tu cuenta.

| Minutos | Demostración | Código para estudiar |
| --- | --- | --- |
| 0–2 | Abre Android Studio, ejecuta la app y consulta `/api/health`. | `app/build.gradle.kts`, `backend/src/main/resources/application-render.properties` |
| 2–5 | Muestra Material 3, navega a Tickets y envía un formulario incompleto. Completa el reporte y explica el indicador de sincronización. | `Barras.kt`, `Theme.kt`, `TicketScreen.kt`, `TicketsViewModel.kt`, `Validators.kt` |
| 5–8 | Toma una foto en Documentos, importa un PDF con Cargar y muestra ambos elementos guardados. | `DocumentosScreen.kt`, `DocumentoDAO`, `Archivos.kt` |
| 8–11 | Muestra un ticket sincronizado, asígnalo, actualiza el avance y revisa el historial. Explica Room, Retrofit y Neon. | `AppDatabase.kt`, `TicketDAO`, `TicketRepository.kt`, `TicketController.java`, `TicketService.java` |
| 11–13 | Ejecuta una prueba y explica el resultado esperado. Muestra cómo se firmó el APK. | `FormularioTicketTest.kt`, `SincronizadorTicketsTest.kt`, `app/build.gradle.kts` |
| 13–15 | Identifica tus commits y tarjetas. Reserva tiempo para el ajuste que solicite el docente. | [Planificación del equipo](PLANIFICACION.md) |

### Ejercicio de cambio en vivo

Cambia el mínimo del título de 4 a 6 en `Validators.tituloTicket`. Ajusta el mensaje y la prueba asociada. Ejecuta la prueba y muestra la retroalimentación en el formulario. Como extensión, aplica el mismo mínimo a `@Size` en `TicketPayload.java` y demuestra que ambos lados validan la misma regla.

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*FormularioTicketTest"
.\gradlew.bat -p backend test
```

Usa el backend local con H2 para ensayar el cambio. Envía un título de cuatro caracteres y comprueba que la validación lo rechaza. Luego usa uno de seis o más y confirma que el ticket queda guardado. En una segunda práctica, añade una etiqueta de texto al formulario y verifica cómo cambia al escribir.

### Qué explicar en una prueba

Usa `CuentasNubeRepositoryTest` o `SincronizadorTicketsTest`. En las pruebas de cuentas se reemplazan Retrofit y el DAO con MockK. Puedes mostrar cómo se comprueba que el repositorio guarda el perfil cuando el servidor acepta las credenciales y que una respuesta 401 impide entrar a una cuenta vinculada.

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*CuentasNubeRepositoryTest"
.\gradlew.bat :app:createDebugUnitTestCoverageReport
.\scripts\medir-cobertura.ps1
```

En POO, explica por qué `TicketsViewModel` hereda de `ViewModel` y `AppDatabase` de `RoomDatabase`. `TicketDAO` y `SpringTicketApi` dan contratos con implementaciones distintas en ejecución y en pruebas. Muestra un cambio que tú puedas explicar y reproducir.
