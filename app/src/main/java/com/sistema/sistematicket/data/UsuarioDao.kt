package com.sistema.sistematicket.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.sistema.sistematicket.model.Usuario

@Dao
interface UsuarioDAO {

    @Insert
    suspend fun insertar(usuario: Usuario)

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Usuario?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    // Reemplaza la contraseña guardada
    @Query("UPDATE usuarios SET clave = :clave WHERE id = :id")
    suspend fun actualizarClave(id: Int, clave: String)

    @Query("UPDATE usuarios SET nombre = :nombre WHERE id = :id")
    suspend fun actualizarNombre(id: Int, nombre: String)

    @Query("UPDATE usuarios SET nombre = :nombre, rol = :rol, clave = :clave, recuperacionHash = NULL WHERE id = :id")
    suspend fun actualizarDesdeNube(id: Int, nombre: String, rol: String, clave: String)

    @Query("UPDATE usuarios SET recuperacionHash = :hash WHERE id = :id")
    suspend fun actualizarRecuperacion(id: Int, hash: String)

    @Query("UPDATE usuarios SET clave = :clave, recuperacionHash = NULL WHERE id = :id AND recuperacionHash = :esperado")
    suspend fun usarRecuperacion(id: Int, esperado: String, clave: String): Int

    @Query("SELECT * FROM usuarios ORDER BY nombre")
    suspend fun listar(): List<Usuario>

    @Query("UPDATE usuarios SET rol = :rol WHERE correo = :correo")
    suspend fun cambiarRol(correo: String, rol: String)
}
