package ua.kpi.lingualearn.server.db

import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table

/** Схема серверної БД (Exposed DSL). */

object UsersTable : LongIdTable("users") {
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 100)
    val displayName = varchar("display_name", 100)
    val createdAt = long("created_at")
}

object CoursesTable : Table("courses") {
    val code = varchar("code", 8)
    val title = varchar("title", 100)
    val nativeCode = varchar("native_code", 8)
    val description = varchar("description", 500)
    override val primaryKey = PrimaryKey(code)
}

object LessonsTable : Table("lessons") {
    val id = long("id")
    val courseCode = varchar("course_code", 8).references(CoursesTable.code, onDelete = ReferenceOption.CASCADE)
    val orderIndex = integer("order_index")
    val title = varchar("title", 100)
    val topic = varchar("topic", 100)
    val level = varchar("level", 4)
    override val primaryKey = PrimaryKey(id)
}

object WordsTable : Table("words") {
    val id = long("id")
    val lessonId = long("lesson_id").references(LessonsTable.id, onDelete = ReferenceOption.CASCADE)
    val term = varchar("term", 100)
    val translation = varchar("translation", 200)
    val transcription = varchar("transcription", 100)
    val example = varchar("example", 300)
    val level = varchar("level", 4)
    override val primaryKey = PrimaryKey(id)
}

object ResultsTable : LongIdTable("results") {
    val userId = reference("user_id", UsersTable, onDelete = ReferenceOption.CASCADE)
    val clientId = varchar("client_id", 64)
    val lessonId = long("lesson_id").nullable()
    val exerciseType = varchar("exercise_type", 20)
    val correct = integer("correct")
    val total = integer("total")
    val xp = integer("xp")
    val durationSec = integer("duration_sec")
    val timestamp = long("timestamp")

    init {
        uniqueIndex("ux_results_user_client", userId, clientId)
        index("ix_results_user_time", false, userId, timestamp)
    }
}

/** Граматична тема: правило (текст пояснення), рівень, порядок у курсі. */
object GrammarTopicsTable : Table("grammar_topics") {
    val id = long("id")
    val courseCode = varchar("course_code", 8).references(CoursesTable.code, onDelete = ReferenceOption.CASCADE)
    val orderIndex = integer("order_index")
    val title = varchar("title", 100)
    val level = varchar("level", 4)
    val rule = text("rule")
    override val primaryKey = PrimaryKey(id)
}

/**
 * Елемент граматичної теми. Одна таблиця для трьох видів (kind):
 * EXAMPLE — приклад до правила, SENTENCE — речення для побудови, GAP — речення з пропуском.
 * options: для GAP — варіанти відповіді, для SENTENCE — зайві слова; alternatives — інші правильні варіанти.
 * Списки зберігаються в одному полі через роздільник "|".
 */
object GrammarItemsTable : Table("grammar_items") {
    val id = long("id")
    val topicId = long("topic_id").references(GrammarTopicsTable.id, onDelete = ReferenceOption.CASCADE)
    val kind = varchar("kind", 10)
    val orderIndex = integer("order_index")
    val text = varchar("text", 300)
    val translation = varchar("translation", 300)
    val options = varchar("options", 300).default("")
    val correctIndex = integer("correct_index").default(0)
    val alternatives = varchar("alternatives", 600).default("")
    override val primaryKey = PrimaryKey(id)

    init {
        index("ix_grammar_items_topic", false, topicId)
    }
}
