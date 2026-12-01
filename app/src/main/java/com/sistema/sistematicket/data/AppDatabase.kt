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
    version = 4
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDAO
    abstract fun documentoDao(): DocumentoDAO
    abstract fun ticketDao(): TicketDAO

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null


        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tickets ADD COLUMN eliminado INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_usuarios_correo ON usuarios(correo)")
            }
        }

        fun obtener(contexto: Context): AppDatabase {
            return instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    contexto.applicationContext,
                    AppDatabase::class.java,
                    "marcela_paz_ticket.db"
                )
                    .addMigrations(MIGRACION_3_4)
                    .build()
                    .also { instancia = it }
            }
        }
    }
}