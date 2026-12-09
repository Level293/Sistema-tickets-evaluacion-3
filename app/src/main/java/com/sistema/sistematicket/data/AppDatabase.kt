package com.sistema.sistematicket.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sistema.sistematicket.model.Documento
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.Usuario

@Database(
    entities = [Usuario::class, Documento::class, Ticket::class],
    version = 5
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDAO
    abstract fun documentoDao(): DocumentoDAO
    abstract fun ticketDao(): TicketDAO

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null


        internal val migraciones: Array<Migration> = (2..4).map { inicial ->
            object : Migration(inicial, 5) {
                override fun migrate(db: SupportSQLiteDatabase) = migrarAEft(db)
            }
        }.toTypedArray()

        private fun columnas(db: SupportSQLiteDatabase, tabla: String): Set<String> =
            db.query("PRAGMA table_info($tabla)").use { filas ->
                buildSet {
                    val indice = filas.getColumnIndexOrThrow("name")
                    while (filas.moveToNext()) add(filas.getString(indice))
                }
            }

        private fun migrarAEft(db: SupportSQLiteDatabase) {
            val usuarios = columnas(db, "usuarios")
            if ("rol" !in usuarios) db.execSQL("ALTER TABLE usuarios ADD COLUMN rol TEXT NOT NULL DEFAULT 'SOLICITANTE'")
            if ("recuperacionHash" !in usuarios) db.execSQL("ALTER TABLE usuarios ADD COLUMN recuperacionHash TEXT")
            db.execSQL("UPDATE usuarios SET rol = 'ADMINISTRADOR' WHERE rol = 'ADMIN_TI'")
            db.execSQL("UPDATE usuarios SET rol = 'RESPONSABLE' WHERE rol = 'MANTENCION'")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_usuarios_correo ON usuarios(correo)")

            val previas = columnas(db, "tickets")
            db.execSQL(
                """CREATE TABLE tickets_eft (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, codigo TEXT NOT NULL,
                    solicitanteCorreo TEXT NOT NULL, solicitanteNombre TEXT NOT NULL, titulo TEXT NOT NULL,
                    descripcion TEXT NOT NULL, categoria TEXT NOT NULL, ubicacion TEXT NOT NULL,
                    prioridad TEXT NOT NULL, estado TEXT NOT NULL, asignadoA TEXT, comentario TEXT NOT NULL,
                    creadoEn INTEGER NOT NULL, actualizadoEn INTEGER NOT NULL, sincronizado INTEGER NOT NULL,
                    eliminado INTEGER NOT NULL, fotoBase64 TEXT, evidenciaBase64 TEXT
                )""".trimIndent()
            )
            if (previas.isNotEmpty()) {
                val eliminado = if ("eliminado" in previas) "eliminado" else "0"
                val foto = if ("fotoBase64" in previas) "fotoBase64" else "NULL"
                val evidencia = if ("evidenciaBase64" in previas) "evidenciaBase64" else "NULL"
                db.execSQL(
                    """INSERT INTO tickets_eft (codigo, solicitanteCorreo, solicitanteNombre, titulo, descripcion,
                        categoria, ubicacion, prioridad, estado, asignadoA, comentario, creadoEn, actualizadoEn,
                        sincronizado, eliminado, fotoBase64, evidenciaBase64)
                        SELECT codigo, solicitanteCorreo, solicitanteNombre, titulo, descripcion, categoria,
                        ubicacion, prioridad, replace(estado, '_', ' '), asignadoA, comentario, creadoEn,
                        actualizadoEn, 0, $eliminado, $foto, $evidencia FROM tickets""".trimIndent()
                )
                db.execSQL("DROP TABLE tickets")
            }
            db.execSQL("ALTER TABLE tickets_eft RENAME TO tickets")
            db.execSQL("CREATE UNIQUE INDEX index_tickets_codigo ON tickets(codigo)")
        }

        fun obtener(contexto: Context): AppDatabase {
            return instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    contexto.applicationContext,
                    AppDatabase::class.java,
                    "marcela_paz_ticket.db"
                )
                    .addMigrations(*migraciones)
                    .build()
                    .also { instancia = it }
            }
        }
    }
}
