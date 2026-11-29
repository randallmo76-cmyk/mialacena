
package data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProductoInventario::class,
        MiembroFamilia::class,
        CompraHistorial::class,
        ComidaHistorial::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AlacenaDatabase : RoomDatabase() {

    abstract fun alacenaDao(): AlacenaDao

    companion object {

        @Volatile
        private var INSTANCE: AlacenaDatabase? = null

        fun getDatabase(context: Context): AlacenaDatabase {
            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlacenaDatabase::class.java,
                    "mi_alacena_db"
                ).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
