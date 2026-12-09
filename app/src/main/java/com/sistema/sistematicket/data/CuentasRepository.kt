package com.sistema.sistematicket.data

import androidx.room.withTransaction
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.utils.Claves
import com.sistema.sistematicket.utils.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Base64

class CuentasRepository(private val db: AppDatabase) {
    private val usuarios = db.usuarioDao()

    suspend fun iniciarSesion(correo: String, clave: String): Usuario? = withContext(Dispatchers.Default) {
        val usuario = usuarios.buscarPorCorreo(correo.trim().lowercase()) ?: return@withContext null
        if (!Claves.verificar(clave, usuario.clave)) return@withContext null
        if (Claves.necesitaActualizar(usuario.clave)) usuarios.actualizarClave(usuario.id, Claves.hashear(clave))
        usuario
    }

    suspend fun registrar(nombre: String, correo: String, clave: String): Boolean {
        if (Validators.nombre(nombre) != null || Validators.correo(correo) != null || Validators.clave(clave) != null) {
            return false
        }
        val correoLimpio = correo.trim().lowercase()
        val hash = withContext(Dispatchers.Default) { Claves.hashear(clave) }
        return db.withTransaction {
            if (usuarios.buscarPorCorreo(correoLimpio) != null) return@withTransaction false
            val rol = if (usuarios.contar() == 0) RolUsuario.ADMINISTRADOR else RolUsuario.SOLICITANTE
            usuarios.insertar(Usuario(nombre = nombre.trim(), correo = correoLimpio, clave = hash, rol = rol.name))
            true
        }
    }

    suspend fun cambiarNombre(id: Int, nombre: String) {
        require(Validators.nombre(nombre) == null)
        usuarios.actualizarNombre(id, nombre.trim())
    }

    suspend fun generarCodigo(id: Int, clave: String): String? = withContext(Dispatchers.Default) {
        val usuario = usuarios.buscarPorId(id) ?: return@withContext null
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
        val usuario = usuarios.buscarPorCorreo(correo.trim().lowercase()) ?: return@withContext false
        val hash = usuario.recuperacionHash ?: return@withContext false
        if (!Claves.verificar(codigo, hash)) return@withContext false
        usuarios.usarRecuperacion(usuario.id, hash, Claves.hashear(clave)) == 1
    }

    suspend fun cambiarRol(administradorId: Int, correo: String, rol: RolUsuario): Boolean = db.withTransaction {
        val administrador = usuarios.buscarPorId(administradorId) ?: return@withTransaction false
        if (RolUsuario.leer(administrador.rol) != RolUsuario.ADMINISTRADOR) return@withTransaction false
        val destino = usuarios.buscarPorCorreo(correo.trim().lowercase()) ?: return@withTransaction false
        if (destino.id == administradorId) return@withTransaction false
        usuarios.cambiarRol(destino.correo, rol.name)
        true
    }
}
