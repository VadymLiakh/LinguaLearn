package ua.kpi.lingualearn.server.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.batchInsert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import ua.kpi.lingualearn.server.AppConfig
import ua.kpi.lingualearn.shared.SeedData

object DatabaseFactory {

    /** Створює пул з'єднань, таблиці та заповнює довідники початковими даними. */
    fun init(config: AppConfig): Database {
        val hikari = HikariConfig().apply {
            jdbcUrl = config.dbUrl
            driverClassName = config.dbDriver
            username = config.dbUser
            password = config.dbPassword
            maximumPoolSize = 5
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_READ_COMMITTED"
        }
        val db = Database.connect(HikariDataSource(hikari))
        transaction(db) {
            SchemaUtils.create(UsersTable, CoursesTable, LessonsTable, WordsTable, ResultsTable)
            seedIfEmpty()
        }
        return db
    }

    private fun seedIfEmpty() {
        if (CoursesTable.selectAll().count() > 0) return
        CoursesTable.batchInsert(SeedData.courses) { c ->
            this[CoursesTable.code] = c.code
            this[CoursesTable.title] = c.title
            this[CoursesTable.nativeCode] = c.nativeCode
            this[CoursesTable.description] = c.description
        }
        LessonsTable.batchInsert(SeedData.lessons) { l ->
            this[LessonsTable.id] = l.id
            this[LessonsTable.courseCode] = l.courseCode
            this[LessonsTable.orderIndex] = l.orderIndex
            this[LessonsTable.title] = l.title
            this[LessonsTable.topic] = l.topic
            this[LessonsTable.level] = l.level
        }
        WordsTable.batchInsert(SeedData.lessons.flatMap { l -> l.words.map { l.id to it } }) { (lessonId, w) ->
            this[WordsTable.id] = w.id
            this[WordsTable.lessonId] = lessonId
            this[WordsTable.term] = w.term
            this[WordsTable.translation] = w.translation
            this[WordsTable.transcription] = w.transcription
            this[WordsTable.example] = w.example
            this[WordsTable.level] = w.level
        }
    }
}

/** Виконання запиту до БД у пулі потоків вводу-виводу, щоб не блокувати обробку HTTP-запитів. */
suspend fun <T> dbQuery(db: Database, block: suspend () -> T): T =
    newSuspendedTransaction(Dispatchers.IO, db) { block() }
