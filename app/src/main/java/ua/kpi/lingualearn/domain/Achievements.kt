package ua.kpi.lingualearn.domain

/** Дані, з яких обчислюються досягнення. */
data class AchievementInput(
    val sessions: Int = 0,             // будь-які завершені сесії вправ
    val totalXp: Int = 0,
    val bestStreak: Int = 0,
    val learnedWords: Int = 0,
    val lessonsCompleted: Int = 0,      // уроки з результатом від 80%
    val grammarCompleted: Int = 0,      // граматичні теми з результатом від 80%
    val perfectSessions: Int = 0,       // сесії без жодної помилки
    val savedWords: Int = 0,
)

enum class AchievementIcon { LESSON, STREAK, WORDS, GRAMMAR, PERFECT, XP, DICTIONARY }

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: AchievementIcon,
    val current: Int,
    val target: Int,
) {
    val unlocked: Boolean get() = current >= target
    val progress: Float get() = (current.toFloat() / target).coerceIn(0f, 1f)
}

/** Набір досягнень (гейміфікація). Чиста функція: легко тестується і не залежить від Android. */
object Achievements {
    const val PASS_PERCENT = 80

    fun compute(i: AchievementInput): List<Achievement> = listOf(
        Achievement("first_session", "Перший крок", "Завершіть першу сесію вправ", AchievementIcon.LESSON, i.sessions, 1),
        Achievement("first_lesson", "Слова засвоєно", "Пройдіть слова розділу на 80%+", AchievementIcon.LESSON, i.lessonsCompleted, 1),
        Achievement("lessons_5", "Старанний учень", "Пройдіть слова 5 розділів", AchievementIcon.LESSON, i.lessonsCompleted, 5),
        Achievement("grammar_1", "Граматик", "Пройдіть граматичну тему на 80%+", AchievementIcon.GRAMMAR, i.grammarCompleted, 1),
        Achievement("grammar_5", "Знавець правил", "Пройдіть 5 граматичних тем", AchievementIcon.GRAMMAR, i.grammarCompleted, 5),
        Achievement("streak_3", "Три дні поспіль", "Займайтеся 3 дні без перерви", AchievementIcon.STREAK, i.bestStreak, 3),
        Achievement("streak_7", "Тиждень практики", "Серія з 7 днів", AchievementIcon.STREAK, i.bestStreak, 7),
        Achievement("words_25", "Словниковий запас", "Вивчіть 25 слів", AchievementIcon.WORDS, i.learnedWords, 25),
        Achievement("words_100", "Сотня слів", "Вивчіть 100 слів", AchievementIcon.WORDS, i.learnedWords, 100),
        Achievement("perfect", "Без жодної помилки", "Пройдіть сесію на 100%", AchievementIcon.PERFECT, i.perfectSessions, 1),
        Achievement("xp_1000", "Тисяча XP", "Наберіть 1000 XP", AchievementIcon.XP, i.totalXp, 1000),
        Achievement("dictionary_10", "Колекціонер слів", "Збережіть 10 слів у словник", AchievementIcon.DICTIONARY, i.savedWords, 10),
    )
}
