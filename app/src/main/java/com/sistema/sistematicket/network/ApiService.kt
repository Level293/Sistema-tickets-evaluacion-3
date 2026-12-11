package com.sistema.sistematicket.network

import com.sistema.sistematicket.BuildConfig

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class ClimaActualDto(
    val temperature_2m: Double,
    val weather_code: Int
)

data class OpenMeteoResponseDto(
    val current: ClimaActualDto?
)

interface SpringTicketApi {
    @GET("api/tickets")
    suspend fun listarTickets(
        @Query("solicitanteCorreo") solicitanteCorreo: String? = null,
        @Query("asignadoA") asignadoA: String? = null
    ): List<TicketPayloadDto>

    @POST("api/tickets")
    suspend fun crearTicket(@Body payload: TicketPayloadDto): TicketPayloadDto

    @PUT("api/tickets/{codigo}")
    suspend fun actualizarTicket(
        @Path("codigo") codigo: String,
        @Body payload: TicketPayloadDto
    ): TicketPayloadDto

    @DELETE("api/tickets/{codigo}")
    suspend fun eliminarTicket(@Path("codigo") codigo: String)

    @GET("api/tickets/{codigo}/historial")
    suspend fun historial(@Path("codigo") codigo: String): List<TicketEventDto>
}

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") latitud: Double = -33.5167,
        @Query("longitude") longitud: Double = -70.6917,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("timezone") timezone: String = "America/Santiago"
    ): OpenMeteoResponseDto
}

fun describirClima(code: Int): String = when (code) {
    0 -> "Despejado"
    1, 2, 3 -> "Parcialmente nublado"
    45, 48 -> "Neblina"
    51, 53, 55, 56, 57 -> "Llovizna"
    61, 63, 65, 66, 67 -> "Lluvia"
    71, 73, 75, 77 -> "Nieve"
    80, 81, 82 -> "Chubascos"
    95, 96, 99 -> "Tormenta eléctrica"
    else -> "Condición variable"
}

object ClienteRed {
    const val URL_BACKEND = BuildConfig.API_BASE_URL

    private val clienteHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val apiLocal: SpringTicketApi by lazy { crearClienteTickets({ "" }) }

    val springTicketApi: SpringTicketApi get() = apiLocal

    fun crearClienteTickets(claveActual: () -> String, tokenActual: () -> String? = { null }): SpringTicketApi {
        val http = clienteHttp.newBuilder().apply {
            followRedirects(false)
            addInterceptor { cadena ->
                val solicitud = cadena.request().newBuilder()
                val token = tokenActual()
                if (token != null) {
                    solicitud.header("Authorization", "Bearer $token")
                } else if (URL_BACKEND.startsWith("https://")) {
                    val clave = claveActual()
                    if (clave.isNotBlank()) solicitud.header("X-MPAZ-Access", clave)
                }
                cadena.proceed(solicitud.build())
            }
        }.build()
        return Retrofit.Builder()
            .baseUrl(URL_BACKEND)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpringTicketApi::class.java)
    }

    val cuentasApi: SpringCuentasApi by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BACKEND)
            .client(clienteHttp.newBuilder().followRedirects(false).readTimeout(150, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpringCuentasApi::class.java)
    }

    val openMeteoApi: OpenMeteoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApi::class.java)
    }
}
