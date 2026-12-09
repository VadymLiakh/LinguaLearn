package ua.kpi.lingualearn.server.repository

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.selectAll
import ua.kpi.lingualearn.server.db.CoursesTable
import ua.kpi.lingualearn.server.db.GrammarItemsTable
import ua.kpi.lingualearn.server.db.GrammarRow
import ua.kpi.lingualearn.server.db.GrammarRows
import ua.kpi.lingualearn.server.db.GrammarTopicsTable
import ua.kpi.lingualearn.server.db.LessonsTable
import ua.kpi.lingualearn.server.db.WordsTable
import ua.kpi.lingualearn.server.db.dbQuery
import ua.kpi.lingualearn.shared.CourseDto
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.shared.LessonDto
import ua.kpi.lingualearn.shared.WordDto

/** Доступ до навчального контенту: курси, уроки, слова, граматичні теми. */
class ContentRepository(private val db: Database) {

    suspend fun courses(): List<CourseDto> = dbQuery(db) {
        val lessonCounts = LessonsTable.selectAll().groupBy({ it[LessonsTable.courseCode] }, { 1 }).mapValues { it.value.size }
        CoursesTable.selectAll().orderBy(CoursesTable.code).map {
            CourseDto(
                code = it[CoursesTable.code],
                title = it[CoursesTable.title],
                nativeCode = it[CoursesTable.nativeCode],
                description = it[CoursesTable.description],
                lessonCount = lessonCounts[it[CoursesTable.code]] ?: 0,
            )
        }
    }

    suspend fun lessons(courseCode: String, withWords: Boolean): List<LessonDto> = dbQuery(db) {
        val lessons = LessonsTable.selectAll()
            .where { LessonsTable.courseCode eq courseCode }
            .orderBy(LessonsTable.orderIndex to SortOrder.ASC)
            .map { it.toLesson() }
        if (!withWords || lessons.isEmpty()) return@dbQuery lessons
        val words = WordsTable.selectAll()
            .where { WordsTable.lessonId inList lessons.map { it.id } }
            .orderBy(WordsTable.id)
            .groupBy({ it[WordsTable.lessonId] }, { it.toWord() })
        lessons.map { it.copy(words = words[it.id].orEmpty()) }
    }

    suspend fun lesson(id: Long): LessonDto? = dbQuery(db) {
        val lesson = LessonsTable.selectAll().where { LessonsTable.id eq id }.singleOrNull()?.toLesson()
            ?: return@dbQuery null
        val words = WordsTable.selectAll().where { WordsTable.lessonId eq id }.orderBy(WordsTable.id).map { it.toWord() }
        lesson.copy(words = words)
    }

    /** Граматичні теми курсу разом з прикладами і вправами (два запити замість N+1). */
    suspend fun grammar(courseCode: String): List<GrammarTopicDto> = dbQuery(db) {
        val topics = GrammarTopicsTable.selectAll()
            .where { GrammarTopicsTable.courseCode eq courseCode }
            .orderBy(GrammarTopicsTable.orderIndex to SortOrder.ASC)
            .map { it.toTopic() }
        if (topics.isEmpty()) return@dbQuery topics
        val rows = GrammarItemsTable.selectAll()
            .where { GrammarItemsTable.topicId inList topics.map { it.id } }
            .map { it.toGrammarRow() }
            .groupBy { it.topicId }
        topics.map { GrammarRows.toTopic(it, rows[it.id].orEmpty()) }
    }

    suspend fun grammarTopic(id: Long): GrammarTopicDto? = dbQuery(db) {
        val topic = GrammarTopicsTable.selectAll().where { GrammarTopicsTable.id eq id }.singleOrNull()?.toTopic()
            ?: return@dbQuery null
        val rows = GrammarItemsTable.selectAll().where { GrammarItemsTable.topicId eq id }.map { it.toGrammarRow() }
        GrammarRows.toTopic(topic, rows)
    }

    private fun ResultRow.toTopic() = GrammarTopicDto(
        id = this[GrammarTopicsTable.id],
        courseCode = this[GrammarTopicsTable.courseCode],
        orderIndex = this[GrammarTopicsTable.orderIndex],
        title = this[GrammarTopicsTable.title],
        level = this[GrammarTopicsTable.level],
        rule = this[GrammarTopicsTable.rule],
    )

    private fun ResultRow.toGrammarRow() = GrammarRow(
        id = this[GrammarItemsTable.id],
        topicId = this[GrammarItemsTable.topicId],
        kind = this[GrammarItemsTable.kind],
        orderIndex = this[GrammarItemsTable.orderIndex],
        text = this[GrammarItemsTable.text],
        translation = this[GrammarItemsTable.translation],
        options = this[GrammarItemsTable.options],
        correctIndex = this[GrammarItemsTable.correctIndex],
        alternatives = this[GrammarItemsTable.alternatives],
    )

    private fun ResultRow.toLesson() = LessonDto(
        id = this[LessonsTable.id],
        courseCode = this[LessonsTable.courseCode],
        orderIndex = this[LessonsTable.orderIndex],
        title = this[LessonsTable.title],
        topic = this[LessonsTable.topic],
        level = this[LessonsTable.level],
    )

    private fun ResultRow.toWord() = WordDto(
        id = this[WordsTable.id],
        term = this[WordsTable.term],
        translation = this[WordsTable.translation],
        transcription = this[WordsTable.transcription],
        example = this[WordsTable.example],
        level = this[WordsTable.level],
    )
}
