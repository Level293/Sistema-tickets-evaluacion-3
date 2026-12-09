package com.sistema.sistematicket.network

import android.content.Context
import com.sistema.sistematicket.utils.AccesoNube
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

data class PerfilRemoto(val correo: String, val nombre: String, val rol: String)
data class AccesoRemoto(val perfil: PerfilRemoto, val token: String)
data class RegistroCuenta(val correo: String, val nombre: String, val clave: String, val invitacion: String, val administrador: Boolean)
data class LoginCuenta(val correo: String, val clave: String)
data class NombreCuenta(val nombre: String)
data class RolCuenta(val correo: String, val rol: String)
data class ClaveCuenta(val clave: String)
data class CodigoCuenta(val codigo: String)
data class RecuperacionCuenta(val correo: String, val codigo: String, val clave: String)

interface SpringCuentasApi {
    @POST("api/cuentas/registro")
    suspend fun registrar(@Body datos: RegistroCuenta): PerfilRemoto

    @POST("api/cuentas/sesion")
    suspend fun entrar(@Body datos: LoginCuenta): AccesoRemoto

    @DELETE("api/cuentas/sesion")
    suspend fun cerrar(@Header("Authorization") sesion: String)

    @PUT("api/cuentas/perfil")
    suspend fun cambiarNombre(@Header("Authorization") sesion: String, @Body datos: NombreCuenta): PerfilRemoto

    @PUT("api/cuentas/roles")
    suspend fun cambiarRol(@Header("Authorization") sesion: String, @Body datos: RolCuenta)

    @POST("api/cuentas/codigo")
    suspend fun generarCodigo(@Header("Authorization") sesion: String, @Body datos: ClaveCuenta): CodigoCuenta

    @POST("api/cuentas/recuperar")
    suspend fun recuperar(@Body datos: RecuperacionCuenta)
}

class CuentasNube(contexto: Context, val api: SpringCuentasApi = ClienteRed.cuentasApi) {
    private val app = contexto.applicationContext

    val invitacion: String get() = AccesoNube.obtener(app)
    val requiereInvitacion: Boolean get() = ClienteRed.URL_BACKEND.startsWith("https://")

    fun autorizacion(correo: String): String? = AccesoNube.token(app, correo)?.let { "Bearer $it" }

    fun vinculada(correo: String): Boolean = AccesoNube.vinculada(app, correo)

    fun marcarVinculada(correo: String) = AccesoNube.marcarVinculada(app, correo)

    fun guardarAcceso(acceso: AccesoRemoto) =
        AccesoNube.guardarToken(app, acceso.perfil.correo, acceso.token)

    fun quitarAcceso() = AccesoNube.quitarToken(app)
}
