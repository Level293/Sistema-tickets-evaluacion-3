# Defensa de MPAZ Ticket

Practica este recorrido antes de la evaluación para poder realizarlo y explicarlo por tu cuenta.

| Minutos | Demostración | Código para estudiar |
| --- | --- | --- |
| 0–2 | Abre Android Studio, ejecuta la app y consulta `/api/health`. | `app/build.gradle.kts`, `backend/src/main/resources/application-render.properties` |
| 2–5 | Muestra Material 3, navega a Tickets y envía un formulario incompleto. Completa el reporte y explica el indicador de sincronización. | `Barras.kt`, `Theme.kt`, `TicketScreen.kt`, `TicketsViewModel.kt`, `Validators.kt` |
| 5–8 | Selecciona una foto en Tickets, prueba cámara o selector en Documentos y muestra cómo cambia la bandeja al cambiar de perfil. | `DocumentosScreen.kt`, `TicketPhotoUtils.kt`, `RolUsuario.kt` |
| 8–11 | Muestra un ticket sincronizado, asígnalo, actualiza el avance y revisa el historial. Explica Room, Retrofit y Neon. | `AppDatabase.kt`, `TicketDAO`, `TicketRepository.kt`, `TicketController.java`, `TicketService.java` |
| 11–13 | Ejecuta una prueba y explica el resultado esperado. Muestra cómo se firmó el APK. | `FormularioTicketTest.kt`, `SincronizadorTicketsTest.kt`, `app/build.gradle.kts` |
| 13–15 | Explica tus commits y practica el ajuste que solicite el docente. | GitHub, Trello y código del cambio |

### Ejercicio de cambio en vivo

Cambia el mínimo del título de 4 a 6 en `Validators.tituloTicket`. Ajusta el mensaje y la prueba asociada. Ejecuta la prueba y muestra la retroalimentación en el formulario. Como extensión, aplica el mismo mínimo a `@Size` en `TicketPayload.java` y demuestra que ambos lados validan la misma regla.

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*FormularioTicketTest"
.\gradlew.bat -p backend test
```

En POO, explica por qué `TicketsViewModel` hereda de `ViewModel` y `AppDatabase` de `RoomDatabase`. `TicketDAO` y `SpringTicketApi` dan contratos con implementaciones distintas en ejecución y en pruebas. Muestra un cambio que tú puedas explicar y reproducir.
