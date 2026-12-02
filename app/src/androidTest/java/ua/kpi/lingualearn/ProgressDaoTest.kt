package ua.kpi.lingualearn

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.lingualearn.data.local.AppDatabase
import ua.kpi.lingualearn.data.local.ResultEntity

/** Інтеграційний тест Room: запис результатів, агрегування прогресу уроків, позначка синхронізації. */
@RunWith(AndroidJUnit4::class)
class ProgressDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun lessonProgressKeepsBestResult() = runBlocking {
        val dao = db.progressDao()
        dao.insertResults(listOf(
            ResultEntity("a", 101, "en", "LESSON", 5, 10, 50, 60, 1L),
            ResultEntity("b", 101, "en", "LESSON", 9, 10, 90, 60, 2L),
        ))
        val progress = dao.observeLessonProgress("en").first()
        assertEquals(1, progress.size)
        assertEquals(90, progress[0].bestPercent)
        assertEquals(2, progress[0].attempts)

        assertEquals(2, dao.unsynced().size)
        dao.markSynced(listOf("a"))
        assertEquals(listOf("b"), dao.unsynced().map { it.clientId })
    }
}
