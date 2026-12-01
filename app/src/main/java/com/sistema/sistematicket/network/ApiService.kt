package com.sistema.sistematicket.network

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
    const val URL_BACKEND = "http://127.0.0.1:8080/"

    private val clienteHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    val springTicketApi: SpringTicketApi by lazy {
        Retrofit.Builder()
            .baseUrl(URL_BACKEND)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpringTicketApi::class.java)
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