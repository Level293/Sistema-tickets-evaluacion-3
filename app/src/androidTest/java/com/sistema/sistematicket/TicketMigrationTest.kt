package com.sistema.sistematicket

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sistema.sistematicket.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketMigrationTest {
    @Test
    fun conservaUsuarioYDocumentoDeLaVersionDos() = verificar(2) { base ->
        assertEquals("Funcionario", base.usuarioDao().buscarPorId(1)?.nombre)
        assertEquals("Manual", base.documentoDao().listar(1).single().nombre)
        assertTrue(base.ticketDao().listarTodos().isEmpty())
    }

    @Test
    fun conservaFotoYEstadoDeLaVersionTres() = verificar(3) { base ->
        val ticket = requireNotNull(base.ticketDao().buscarPorCodigo("MP-ANTIGUO"))
        assertEquals("EN PROCESO", ticket.estado)
        assertEquals("foto-de-prueba", ticket.fotoBase64)
        assertEquals("ADMINISTRADOR", base.usuarioDao().buscarPorId(1)?.rol)
    }

    private fun verificar(version: Int, revisar: suspend (AppDatabase) -> Unit) {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val nombre = "migracion-eft-$version.db"
        val path = contexto.getDatabasePath(nombre)
        path.parentFile?.mkdirs()
        contexto.deleteDatabase(nombre)
        SQLiteDatabase.openOrCreateDatabase(path, null).use { anterior ->
            anterior.execSQL("CREATE TABLE usuarios (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL, correo TEXT NOT NULL, clave TEXT NOT NULL)")
            anterior.execSQL("INSERT INTO usuarios VALUES(1, 'Funcionario', 'demo@example.test', 'Clave123')")
            anterior.execSQL("CREATE TABLE documentos (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, usuarioId INTEGER NOT NULL, nombre TEXT NOT NULL, uri TEXT NOT NULL, tipo TEXT NOT NULL, mime TEXT NOT NULL, fecha INTEGER NOT NULL)")
            anterior.execSQL("INSERT INTO documentos VALUES(1, 1, 'Manual', 'content://demo', 'PDF', 'application/pdf', 10)")
            if (version == 3) {
                anterior.execSQL("ALTER TABLE usuarios ADD COLUMN rol TEXT NOT NULL DEFAULT 'SOLICITANTE'")
                anterior.execSQL("UPDATE usuarios SET rol='ADMIN_TI'")
                anterior.execSQL("""CREATE TABLE tickets (
                    codigo TEXT NOT NULL PRIMARY KEY, solicitanteCorreo TEXT NOT NULL, solicitanteNombre TEXT NOT NULL,
                    titulo TEXT NOT NULL, descripcion TEXT NOT NULL, categoria TEXT NOT NULL, ubicacion TEXT NOT NULL,
                    fotoBase64 TEXT, prioridad TEXT NOT NULL, estado TEXT NOT NULL, asignadoA TEXT, comentario TEXT NOT NULL,
                    creadoEn INTEGER NOT NULL, actualizadoEn INTEGER NOT NULL, sincronizado INTEGER NOT NULL, evidenciaBase64 TEXT
                )""".trimIndent())
                anterior.execSQL("INSERT INTO tickets VALUES('MP-ANTIGUO','demo@example.test','Funcionario','Luz sin encender','Luz averiada en sala','Infraestructura','Sala','foto-de-prueba','MEDIA','EN_PROCESO',NULL,'',10,11,1,NULL)")
            }
            anterior.version = version
        }
        val base = Room.databaseBuilder(contexto, AppDatabase::class.java, nombre)
            .addMigrations(*AppDatabase.migraciones).build()
        try {
            runBlocking { revisar(base) }
        } finally {
            base.close()
            contexto.deleteDatabase(nombre)
        }
    }
}
