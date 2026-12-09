package com.sistema.sistematicket.data

import androidx.room.withTransaction
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.network.AccesoRemoto
import com.sistema.sistematicket.network.ClaveCuenta
import com.sistema.sistematicket.network.CuentasNube
import com.sistema.sistematicket.network.LoginCuenta
import com.sistema.sistematicket.network.NombreCuenta
import com.sistema.sistematicket.network.RecuperacionCuenta
import com.sistema.sistematicket.network.RegistroCuenta
import com.sistema.sistematicket.network.RolCuenta
import com.sistema.sistematicket.utils.Claves
import com.sistema.sistematicket.utils.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.security.SecureRandom
import java.util.Base64

class CuentasRepository(private val db: AppDatabase, private val nube: CuentasNube? = null) {
    private val usuarios = db.usuarioDao()
    val requiereInvitacion: Boolean get() = nube?.requiereInvitacion == true
    val invitacionGuardada: String get() = nube?.invitacion.orEmpty()

    fun vinculada(usuario: Usuario): Boolean = nube?.vinculada(usuario.correo) == true

    suspend fun iniciarSesion(correo: String, clave: String): Usuario? {
        if (nube == null) return entrarLocal(correo, clave)
        val normalizado = correo.trim().lowercase()
        return try {
            guardarAcceso(nube.api.entrar(LoginCuenta(normalizado, clave)), clave)
        } catch (e: HttpException) {
            if (e.code() != 401) throw e
            if (nube.vinculada(normalizado)) null else entrarLocal(normalizado, clave)
        } catch (e: IOException) {
            entrarLocal(normalizado, clave) ?: throw e
        }
    }

    private suspend fun entrarLocal(correo: String, clave: String): Usuario? = withContext(Dispatchers.Default) {
        val usuario = usuarios.buscarPorCorreo(correo.trim().lowercase()) ?: return@withContext null
        if (!Claves.verificar(clave, usuario.clave)) return@withContext null
        if (Claves.necesitaActualizar(usuario.clave)) usuarios.actualizarClave(usuario.id, Claves.hashear(clave))
        usuario
    }

    suspend fun registrar(nombre: String, correo: String, clave: String, invitacion: String = "",
                          administrador: Boolean = false): Boolean {
        if (Validators.nombre(nombre) != null || Validators.correo(correo) != null || Validators.clave(clave) != null) {
            return false
        }
        val correoLimpio = correo.trim().lowercase()
        if (nube != null) {
            return try {
                nube.api.registrar(RegistroCuenta(correoLimpio, nombre.trim(), clave, invitacion.trim(), administrador))
                nube.marcarVinculada(correoLimpio)
                true
            } catch (e: HttpException) {
                if (e.code() == 409) false else throw e
            }
        }
        val hash = withContext(Dispatchers.Default) { Claves.hashear(clave) }
        return db.withTransaction {
            if (usuarios.buscarPorCorreo(correoLimpio) != null) return@withTransaction false
            val rol = if (usuarios.contar() == 0) RolUsuario.ADMINISTRADOR else RolUsuario.SOLICITANTE
            usuarios.insertar(Usuario(nombre = nombre.trim(), correo = correoLimpio, clave = hash, rol = rol.name))
            true
        }
    }

    suspend fun vincular(usuario: Usuario, clave: String, invitacion: String): Boolean {
        val servidor = nube ?: return false
        if (entrarLocal(usuario.correo, clave) == null) return false
        try {
            servidor.api.registrar(RegistroCuenta(usuario.correo, usuario.nombre, clave, invitacion.trim(),
                RolUsuario.leer(usuario.rol) == RolUsuario.ADMINISTRADOR))
        } catch (e: HttpException) {
            if (e.code() != 409) throw e
        }
        return try {
            guardarAcceso(servidor.api.entrar(LoginCuenta(usuario.correo, clave)), clave)
            true
        } catch (e: HttpException) {
            if (e.code() == 401) false else throw e
        }
    }

    private suspend fun guardarAcceso(acceso: AccesoRemoto, clave: String): Usuario {
        val perfil = acceso.perfil
        val hash = withContext(Dispatchers.Default) { Claves.hashear(clave) }
        val usuario = db.withTransaction {
            val local = usuarios.buscarPorCorreo(perfil.correo)
            if (local == null) {
                val nuevo = Usuario(nombre = perfil.nombre, correo = perfil.correo, clave = hash, rol = perfil.rol)
                usuarios.insertar(nuevo)
                checkNotNull(usuarios.buscarPorCorreo(perfil.correo))
            } else {
                usuarios.actualizarDesdeNube(local.id, perfil.nombre, perfil.rol, hash)
                local.copy(nombre = perfil.nombre, rol = perfil.rol, clave = hash, recuperacionHash = null)
            }
        }
        nube?.guardarAcceso(acceso)
        return usuario
    }

    suspend fun cambiarNombre(id: Int, nombre: String) {
        require(Validators.nombre(nombre) == null)
        val usuario = usuarios.buscarPorId(id)
        val token = usuario?.let { autorizacion(it) }
        if (token != null) nube?.api?.cambiarNombre(token, NombreCuenta(nombre.trim()))
        usuarios.actualizarNombre(id, nombre.trim())
    }

    suspend fun generarCodigo(id: Int, clave: String): String? = withContext(Dispatchers.Default) {
        val usuario = usuarios.buscarPorId(id) ?: return@withContext null
        val token = autorizacion(usuario)
        if (token != null && nube != null) {
            return@withContext try {
                nube.api.generarCodigo(token, ClaveCuenta(clave)).codigo
            } catch (e: HttpException) {
                if (e.code() == 401) null else throw e
            }
        }
        if (!Claves.verificar(clave, usuario.clave)) return@withContext null
        val bytes = ByteArray(16).also(SecureRandom()::nextBytes)
        val codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        usuarios.actualizarRecuperacion(id, Claves.hashear(codigo))
        codigo
    }

    suspend fun recuperar(correo: String, codigo: String, clave: String): Boolean = withContext(Dispatchers.Default) {
        if (Validators.correo(correo) != null || Validators.clave(clave) != null || codigo.length != 22) {
            return@withContext false
        }
        val normalizado = correo.trim().lowercase()
        if (nube != null && (nube.vinculada(normalizado) || usuarios.buscarPorCorreo(normalizado) == null)) {
            return@withContext try {
                nube.api.recuperar(RecuperacionCuenta(normalizado, codigo, clave))
                usuarios.buscarPorCorreo(normalizado)?.let { usuarios.actualizarClave(it.id, Claves.hashear(clave)) }
                true
            } catch (e: HttpException) {
                if (e.code() == 401) false else throw e
            }
        }
        val usuario = usuarios.buscarPorCorreo(normalizado) ?: return@withContext false
        val hash = usuario.recuperacionHash ?: return@withContext false
        if (!Claves.verificar(codigo, hash)) return@withContext false
        usuarios.usarRecuperacion(usuario.id, hash, Claves.hashear(clave)) == 1
    }

    suspend fun cambiarRol(administradorId: Int, correo: String, rol: RolUsuario): Boolean {
        val administrador = usuarios.buscarPorId(administradorId) ?: return false
        val normalizado = correo.trim().lowercase()
        if (RolUsuario.leer(administrador.rol) != RolUsuario.ADMINISTRADOR || administrador.correo == normalizado) return false
        val token = autorizacion(administrador)
        if (token != null && nube != null) {
            try {
                nube.api.cambiarRol(token, RolCuenta(normalizado, rol.name))
            } catch (e: HttpException) {
                if (e.code() == 404 || e.code() == 403) return false
                throw e
            }
        } else if (usuarios.buscarPorCorreo(normalizado) == null) return false
        usuarios.cambiarRol(normalizado, rol.name)
        return true
    }

    suspend fun cerrarSesionRemota(usuario: Usuario) {
        val token = nube?.autorizacion(usuario.correo) ?: return
        try {
            nube.api.cerrar(token)
        } finally {
            nube.quitarAcceso()
        }
    }

    private fun autorizacion(usuario: Usuario): String? {
        if (!vinculada(usuario)) return null
        return nube?.autorizacion(usuario.correo)
            ?: throw IOException("Vuelve a iniciar sesión para actualizar tu cuenta")
    }
}
