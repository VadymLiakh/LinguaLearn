package ua.kpi.lingualearn.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentDao {
    @Query("SELECT * FROM courses ORDER BY code")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun courseCount(): Int

    @Query("SELECT * FROM lessons WHERE courseCode = :courseCode ORDER BY orderIndex")
    fun observeLessons(courseCode: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE courseCode = :courseCode ORDER BY orderIndex")
    suspend fun lessons(courseCode: String): List<LessonEntity>

    @Query("SELECT * FROM lessons WHERE id = :id")
    suspend fun lesson(id: Long): LessonEntity?

    @Query("SELECT * FROM words WHERE lessonId = :lessonId ORDER BY id")
    suspend fun words(lessonId: Long): List<WordEntity>

    @Query("SELECT * FROM words WHERE lessonId IN (SELECT id FROM lessons WHERE courseCode = :courseCode)")
    suspend fun wordsOfCourse(courseCode: String): List<WordEntity>

    /** Слова курсу, які вже траплялися у вправах: спершу найслабші і найдавніші. */
    @Query(
        "SELECT w.* FROM words w JOIN word_progress p ON p.wordId = w.id " +
            "WHERE w.lessonId IN (SELECT id FROM lessons WHERE courseCode = :courseCode) " +
            "ORDER BY p.strength ASC, p.lastSeenAt ASC LIMIT :limit",
    )
    suspend fun weakestSeenWords(courseCode: String, limit: Int): List<WordEntity>

    @Upsert suspend fun upsertCourses(items: List<CourseEntity>)
    @Upsert suspend fun upsertLessons(items: List<LessonEntity>)
    @Upsert suspend fun upsertWords(items: List<WordEntity>)

    @Transaction
    suspend fun replaceContent(courses: List<CourseEntity>, lessons: List<LessonEntity>, words: List<WordEntity>) {
        upsertCourses(courses)
        upsertLessons(lessons)
        upsertWords(words)
    }
}

@Dao
interface ProgressDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResults(items: List<ResultEntity>)

    @Query("SELECT * FROM results ORDER BY timestamp")
    fun observeResults(): Flow<List<ResultEntity>>

    @Query("SELECT * FROM results WHERE synced = 0")
    suspend fun unsynced(): List<ResultEntity>

    @Query("SELECT COUNT(*) FROM results WHERE synced = 0")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("UPDATE results SET synced = 1 WHERE clientId IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query(
        """SELECT lessonId AS lessonId, MAX(correct * 100 / total) AS bestPercent, COUNT(*) AS attempts
           FROM results WHERE exerciseType = 'LESSON' AND total > 0 AND lessonId IS NOT NULL
           AND courseCode = :courseCode GROUP BY lessonId"""
    )
    fun observeLessonProgress(courseCode: String): Flow<List<LessonProgress>>

    @Query(
        """SELECT lessonId AS topicId, MAX(correct * 100 / total) AS bestPercent, COUNT(*) AS attempts
           FROM results WHERE exerciseType = 'GRAMMAR' AND total > 0 AND lessonId IS NOT NULL
           AND courseCode = :courseCode GROUP BY lessonId"""
    )
    fun observeTopicProgress(courseCode: String): Flow<List<TopicProgress>>

    @Query("SELECT * FROM word_progress WHERE wordId IN (:ids)")
    suspend fun wordProgress(ids: List<Long>): List<WordProgressEntity>

    @Upsert suspend fun upsertWordProgress(items: List<WordProgressEntity>)

    @Query("SELECT COUNT(*) FROM word_progress WHERE strength >= 3")
    fun observeLearnedWordsCount(): Flow<Int>

    @Query("DELETE FROM results")
    suspend fun clearResults()
}

@Dao
interface SavedWordDao {
    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedWordEntity>>

    @Query("SELECT * FROM saved_words WHERE nextReviewAt <= :now ORDER BY box, nextReviewAt LIMIT :limit")
    suspend fun due(now: Long, limit: Int): List<SavedWordEntity>

    @Query("SELECT COUNT(*) FROM saved_words WHERE nextReviewAt <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    @Query("SELECT * FROM saved_words WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<SavedWordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(word: SavedWordEntity): Long

    @Upsert suspend fun upsert(items: List<SavedWordEntity>)

    @Delete suspend fun delete(word: SavedWordEntity)
}

@Dao
interface GrammarDao {
    @Query("SELECT * FROM grammar_topics WHERE courseCode = :courseCode ORDER BY orderIndex")
    fun observeTopics(courseCode: String): Flow<List<GrammarTopicEntity>>

    @Query("SELECT * FROM grammar_topics WHERE id = :id")
    suspend fun topic(id: Long): GrammarTopicEntity?

    @Query("SELECT * FROM grammar_items WHERE topicId = :topicId ORDER BY kind, orderIndex")
    suspend fun items(topicId: Long): List<GrammarItemEntity>

    @Query("SELECT COUNT(*) FROM grammar_topics")
    suspend fun topicCount(): Int

    @Upsert suspend fun upsertTopics(items: List<GrammarTopicEntity>)
    @Upsert suspend fun upsertItems(items: List<GrammarItemEntity>)

    @Query("DELETE FROM grammar_items WHERE topicId IN (:topicIds)")
    suspend fun deleteItems(topicIds: List<Long>)

    /** Атомарна заміна тем: старі елементи видаляються, щоб не лишилося застарілих вправ. */
    @Transaction
    suspend fun replace(topics: List<GrammarTopicEntity>, items: List<GrammarItemEntity>) {
        upsertTopics(topics)
        deleteItems(topics.map { it.id })
        upsertItems(items)
    }
}
