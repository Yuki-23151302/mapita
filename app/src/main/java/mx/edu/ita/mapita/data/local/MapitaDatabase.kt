package mx.edu.ita.mapita.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import mx.edu.ita.mapita.data.local.dao.AcademicoDao
import mx.edu.ita.mapita.data.local.dao.CampusDao
import mx.edu.ita.mapita.data.local.dao.EventoDao
import mx.edu.ita.mapita.data.local.dao.ReporteDao
import mx.edu.ita.mapita.data.local.dao.UsuarioDao
import mx.edu.ita.mapita.data.local.entity.AsistenciaEntity
import mx.edu.ita.mapita.data.local.entity.AvisoCambioSalonEntity
import mx.edu.ita.mapita.data.local.entity.ClaseEntity
import mx.edu.ita.mapita.data.local.entity.EdificioEntity
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.local.entity.InscripcionEntity
import mx.edu.ita.mapita.data.local.entity.JustificanteEntity
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import mx.edu.ita.mapita.data.local.entity.SalonEntity
import mx.edu.ita.mapita.data.local.entity.SeguimientoReporteEntity
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity

@Database(
    entities = [
        UsuarioEntity::class, EdificioEntity::class, SalonEntity::class, ClaseEntity::class,
        InscripcionEntity::class, AsistenciaEntity::class, JustificanteEntity::class,
        AvisoCambioSalonEntity::class, EventoEntity::class, ReporteEntity::class,
        SeguimientoReporteEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class MapitaDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun campusDao(): CampusDao
    abstract fun academicoDao(): AcademicoDao
    abstract fun eventoDao(): EventoDao
    abstract fun reporteDao(): ReporteDao

    companion object {
        private const val NOMBRE = "mapita.db"

        /** v4: el evento guarda su lugar exacto en el mapa (conserva cuentas, reportes y eventos). */
        val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE evento ADD COLUMN elemento_id TEXT")
            }
        }

        fun crear(context: Context): MapitaDatabase =
            Room.databaseBuilder(context.applicationContext, MapitaDatabase::class.java, NOMBRE)
                // Mientras el esquema esté en desarrollo se recrea; en producción se agregan migraciones.
                .addMigrations(MIGRACION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
