package ua.kpi.lingualearn.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Локальна БД SQLite (Room). Розділ 6: база даних для збереження та отримання інформації. */
@Database(
    entities = [
        CourseEntity::class, LessonEntity::class, WordEntity::class,
        WordProgressEntity::class, ResultEntity::class, SavedWordEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
    abstract fun progressDao(): ProgressDao
    abstract fun savedWordDao(): SavedWordDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "lingualearn.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
