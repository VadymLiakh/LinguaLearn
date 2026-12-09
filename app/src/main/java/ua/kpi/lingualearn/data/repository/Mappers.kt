package ua.kpi.lingualearn.data.repository

import ua.kpi.lingualearn.data.local.CourseEntity
import ua.kpi.lingualearn.data.local.GrammarItemEntity
import ua.kpi.lingualearn.data.local.GrammarTopicEntity
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.local.ResultEntity
import ua.kpi.lingualearn.data.local.SavedWordEntity
import ua.kpi.lingualearn.data.local.WordEntity
import ua.kpi.lingualearn.domain.StudyWord
import ua.kpi.lingualearn.shared.CourseDto
import ua.kpi.lingualearn.shared.GapDto
import ua.kpi.lingualearn.shared.GrammarExampleDto
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.shared.LessonDto
import ua.kpi.lingualearn.shared.ResultDto
import ua.kpi.lingualearn.shared.SentenceDto
import ua.kpi.lingualearn.shared.WordDto

/** Перетворення між DTO (мережа), Entity (Room) та доменними моделями. */

fun CourseDto.toEntity() = CourseEntity(code, title, nativeCode, description, lessonCount)

fun LessonDto.toEntity() = LessonEntity(id, courseCode, orderIndex, title, topic, level)

fun WordDto.toEntity(lessonId: Long) = WordEntity(id, lessonId, term, translation, transcription, example, level)

fun LessonEntity.toDto(words: List<WordEntity>) = LessonDto(
    id, courseCode, orderIndex, title, topic, level,
    words.map { WordDto(it.id, it.term, it.translation, it.transcription, it.example, it.level) },
)

fun ResultEntity.toDto() = ResultDto(clientId, lessonId, exerciseType, correct, total, xp, durationSec, timestamp)

fun ResultDto.toEntity(courseCode: String) = ResultEntity(
    clientId, lessonId, courseCode, exerciseType, correct, total, xp, durationSec, timestamp, synced = true,
)

fun WordEntity.toStudyWord(lang: String) = StudyWord(id, term, translation, transcription, example, lang)

/** Для збереженого слова «термін» — слово іноземною мовою, «переклад» — рідною. */
fun SavedWordEntity.toStudyWord() = StudyWord(-id, term, translation, transcription, note, sourceLang)

// ---- Граматика: тема-DTO ⇄ рядки Room (така ж схема, як на сервері) ----

private const val SEP = "|"
private fun List<String>.joinItems() = joinToString(SEP)
private fun String.splitItems() = if (isEmpty()) emptyList() else split(SEP)

fun GrammarTopicDto.toEntity() = GrammarTopicEntity(id, courseCode, orderIndex, title, level, rule)

fun GrammarTopicDto.toItemEntities(): List<GrammarItemEntity> =
    examples.mapIndexed { i, e -> GrammarItemEntity(id * 100 + 80 + (i + 1), id, "EXAMPLE", i, e.sentence, e.translation) } +
        sentences.mapIndexed { i, s ->
            GrammarItemEntity(s.id, id, "SENTENCE", i, s.text, s.translation, s.distractors.joinItems(), 0, s.alternatives.joinItems())
        } +
        gaps.mapIndexed { i, g -> GrammarItemEntity(g.id, id, "GAP", i, g.sentence, g.translation, g.options.joinItems(), g.correctIndex) }

fun GrammarTopicEntity.toDto(items: List<GrammarItemEntity>): GrammarTopicDto {
    val byKind = items.sortedBy { it.orderIndex }.groupBy { it.kind }
    return GrammarTopicDto(
        id = id, courseCode = courseCode, orderIndex = orderIndex, title = title, level = level, rule = rule,
        examples = byKind["EXAMPLE"].orEmpty().map { GrammarExampleDto(it.text, it.translation) },
        sentences = byKind["SENTENCE"].orEmpty().map {
            SentenceDto(it.id, it.text, it.translation, it.options.splitItems(), it.alternatives.splitItems())
        },
        gaps = byKind["GAP"].orEmpty().map { GapDto(it.id, it.text, it.translation, it.options.splitItems(), it.correctIndex) },
    )
}
