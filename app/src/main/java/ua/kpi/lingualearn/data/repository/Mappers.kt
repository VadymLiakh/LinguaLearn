package ua.kpi.lingualearn.data.repository

import ua.kpi.lingualearn.data.local.CourseEntity
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.local.ResultEntity
import ua.kpi.lingualearn.data.local.SavedWordEntity
import ua.kpi.lingualearn.data.local.WordEntity
import ua.kpi.lingualearn.domain.StudyWord
import ua.kpi.lingualearn.shared.CourseDto
import ua.kpi.lingualearn.shared.LessonDto
import ua.kpi.lingualearn.shared.ResultDto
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
