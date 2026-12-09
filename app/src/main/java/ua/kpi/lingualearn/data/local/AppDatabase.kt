package ua.kpi.lingualearn.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Локальна БД SQLite (Room). Розділ 6: база даних для збереження та отримання інформації. */
@Database(
    entities = [
        CourseEntity::class, LessonEntity::class, WordEntity::class,
        WordProgressEntity::class, ResultEntity::class, SavedWordEntity::class,
        GrammarTopicEntity::class, GrammarItemEntity::class,
    ],
    // Версія 2: додано таблиці граматики. Автоматична міграція 1 → 2 зберігає прогрес користувача.
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
    abstract fun progressDao(): ProgressDao
    abstract fun savedWordDao(): SavedWordDao
    abstract fun grammarDao(): GrammarDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "lingualearn.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
