package ua.kpi.lingualearn.server.db

import ua.kpi.lingualearn.shared.GapDto
import ua.kpi.lingualearn.shared.GrammarExampleDto
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.shared.SentenceDto

/** Рядок таблиці grammar_items і перетворення «DTO теми ⇄ плоскі рядки». */
data class GrammarRow(
    val id: Long,
    val topicId: Long,
    val kind: String,
    val orderIndex: Int,
    val text: String,
    val translation: String,
    val options: String = "",
    val correctIndex: Int = 0,
    val alternatives: String = "",
)

object GrammarRows {
    const val EXAMPLE = "EXAMPLE"
    const val SENTENCE = "SENTENCE"
    const val GAP = "GAP"
    private const val SEP = "|"

    private fun join(list: List<String>) = list.joinToString(SEP)
    private fun split(s: String) = if (s.isEmpty()) emptyList() else s.split(SEP)

    fun fromTopics(topics: List<GrammarTopicDto>): List<GrammarRow> = topics.flatMap { t ->
        t.examples.mapIndexed { i, e -> GrammarRow(t.id * 100 + 80 + (i + 1), t.id, EXAMPLE, i, e.sentence, e.translation) } +
            t.sentences.mapIndexed { i, s ->
                GrammarRow(s.id, t.id, SENTENCE, i, s.text, s.translation, join(s.distractors), 0, join(s.alternatives))
            } +
            t.gaps.mapIndexed { i, g -> GrammarRow(g.id, t.id, GAP, i, g.sentence, g.translation, join(g.options), g.correctIndex) }
    }

    /** Збирає тему з рядків elements (вже відсортованих за orderIndex). */
    fun toTopic(topic: GrammarTopicDto, rows: List<GrammarRow>): GrammarTopicDto {
        val byKind = rows.sortedBy { it.orderIndex }.groupBy { it.kind }
        return topic.copy(
            examples = byKind[EXAMPLE].orEmpty().map { GrammarExampleDto(it.text, it.translation) },
            sentences = byKind[SENTENCE].orEmpty().map {
                SentenceDto(it.id, it.text, it.translation, split(it.options), split(it.alternatives))
            },
            gaps = byKind[GAP].orEmpty().map { GapDto(it.id, it.text, it.translation, split(it.options), it.correctIndex) },
        )
    }
}
