package ua.kpi.lingualearn.server.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.batchInsert
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import ua.kpi.lingualearn.server.AppConfig
import ua.kpi.lingualearn.shared.GrammarSeed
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
            SchemaUtils.create(
                UsersTable, CoursesTable, LessonsTable, WordsTable, ResultsTable,
                GrammarTopicsTable, GrammarItemsTable,
            )
            seedMissing()
        }
        return db
    }

    /**
     * Додає вбудований контент, якого ще немає в БД (за первинним ключем).
     * Так нові уроки і граматичні теми з'являються і в базі, створеній попередньою версією сервера,
     * а дані користувачів не змінюються.
     */
    private fun seedMissing() {
        val courseCodes = CoursesTable.selectAll().map { it[CoursesTable.code] }.toSet()
        CoursesTable.batchInsert(SeedData.courses.filter { it.code !in courseCodes }) { c ->
            this[CoursesTable.code] = c.code
            this[CoursesTable.title] = c.title
            this[CoursesTable.nativeCode] = c.nativeCode
            this[CoursesTable.description] = c.description
        }
        val lessonIds = LessonsTable.selectAll().map { it[LessonsTable.id] }.toSet()
        val newLessons = SeedData.lessons.filter { it.id !in lessonIds }
        LessonsTable.batchInsert(newLessons) { l ->
            this[LessonsTable.id] = l.id
            this[LessonsTable.courseCode] = l.courseCode
            this[LessonsTable.orderIndex] = l.orderIndex
            this[LessonsTable.title] = l.title
            this[LessonsTable.topic] = l.topic
            this[LessonsTable.level] = l.level
        }
        WordsTable.batchInsert(newLessons.flatMap { l -> l.words.map { l.id to it } }) { (lessonId, w) ->
            this[WordsTable.id] = w.id
            this[WordsTable.lessonId] = lessonId
            this[WordsTable.term] = w.term
            this[WordsTable.translation] = w.translation
            this[WordsTable.transcription] = w.transcription
            this[WordsTable.example] = w.example
            this[WordsTable.level] = w.level
        }
        // Виправлення у вбудованих словах (наприклад, додані артиклі) переносяться і в наявну БД.
        val existingWords = WordsTable.selectAll().associate { it[WordsTable.id] to it[WordsTable.term] }
        SeedData.lessons.filter { it.id in lessonIds }.flatMap { it.words }
            .filter { w -> existingWords[w.id] != null && existingWords[w.id] != w.term }
            .forEach { w ->
                WordsTable.update({ WordsTable.id eq w.id }) {
                    it[term] = w.term
                    it[translation] = w.translation
                    it[example] = w.example
                }
            }
        // Нові уроки і теми вставляються в курс за рівнем, тому порядок наявних теж оновлюємо.
        val lessonOrder = LessonsTable.selectAll().associate { it[LessonsTable.id] to it[LessonsTable.orderIndex] }
        SeedData.lessons.filter { it.id in lessonIds && lessonOrder[it.id] != it.orderIndex }.forEach { l ->
            LessonsTable.update({ LessonsTable.id eq l.id }) { it[orderIndex] = l.orderIndex }
        }
        val topicOrder = GrammarTopicsTable.selectAll().associate { it[GrammarTopicsTable.id] to it[GrammarTopicsTable.orderIndex] }
        GrammarSeed.topics.filter { topicOrder[it.id] != null && topicOrder[it.id] != it.orderIndex }.forEach { t ->
            GrammarTopicsTable.update({ GrammarTopicsTable.id eq t.id }) { it[orderIndex] = t.orderIndex }
        }
        val topicIds = GrammarTopicsTable.selectAll().map { it[GrammarTopicsTable.id] }.toSet()
        val newTopics = GrammarSeed.topics.filter { it.id !in topicIds }
        GrammarTopicsTable.batchInsert(newTopics) { t ->
            this[GrammarTopicsTable.id] = t.id
            this[GrammarTopicsTable.courseCode] = t.courseCode
            this[GrammarTopicsTable.orderIndex] = t.orderIndex
            this[GrammarTopicsTable.title] = t.title
            this[GrammarTopicsTable.level] = t.level
            this[GrammarTopicsTable.rule] = t.rule
        }
        GrammarItemsTable.batchInsert(GrammarRows.fromTopics(newTopics)) { r ->
            this[GrammarItemsTable.id] = r.id
            this[GrammarItemsTable.topicId] = r.topicId
            this[GrammarItemsTable.kind] = r.kind
            this[GrammarItemsTable.orderIndex] = r.orderIndex
            this[GrammarItemsTable.text] = r.text
            this[GrammarItemsTable.translation] = r.translation
            this[GrammarItemsTable.options] = r.options
            this[GrammarItemsTable.correctIndex] = r.correctIndex
            this[GrammarItemsTable.alternatives] = r.alternatives
        }
    }
}

/** Виконання запиту до БД у пулі потоків вводу-виводу, щоб не блокувати обробку HTTP-запитів. */
suspend fun <T> dbQuery(db: Database, block: suspend () -> T): T =
    newSuspendedTransaction(Dispatchers.IO, db) { block() }
