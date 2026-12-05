package com.sakuhadir.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sakuhadir.Config

@Database(
    entities = [Kelas::class, Murid::class, Absensi::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun absensiDao(): AbsensiDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `kelas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nama` TEXT NOT NULL, `dibuat` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO `kelas` (`id`, `nama`, `dibuat`) VALUES (1, ?, ?)",
                    arrayOf<Any>(Config.namaKelas, System.currentTimeMillis())
                )
                db.execSQL(
                    "ALTER TABLE `murid` ADD COLUMN `kelasId` INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_murid_kelasId` ON `murid` (`kelasId`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "absensi.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.execSQL(
                                "INSERT OR IGNORE INTO `kelas` (`id`, `nama`, `dibuat`) VALUES (1, ?, ?)",
                                arrayOf<Any>(Config.namaKelas, System.currentTimeMillis())
                            )
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
