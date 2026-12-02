package ua.kpi.lingualearn.server.repository

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import ua.kpi.lingualearn.server.db.ResultsTable
import ua.kpi.lingualearn.server.db.dbQuery
import ua.kpi.lingualearn.shared.ResultDto
import ua.kpi.lingualearn.shared.SyncResponse

/** Збереження результатів вправ та читання історії прогресу користувача. */
class ProgressRepository(private val db: Database) {

    /**
     * Ідемпотентне збереження: запис з тим самим clientId повторно не додається,
     * тому застосунок може безпечно повторювати синхронізацію після обриву зв'язку.
     */
    suspend fun saveResults(userId: Long, results: List<ResultDto>): SyncResponse = dbQuery(db) {
        val existing = ResultsTable.selectAll()
            .where { (ResultsTable.userId eq userId) and (ResultsTable.clientId inList results.map { it.clientId }) }
            .map { it[ResultsTable.clientId] }
            .toSet()
        var accepted = 0
        results.distinctBy { it.clientId }.filter { it.clientId !in existing }.forEach { r ->
            ResultsTable.insert {
                it[ResultsTable.userId] = userId
                it[clientId] = r.clientId
                it[lessonId] = r.lessonId
                it[exerciseType] = r.exerciseType
                it[correct] = r.correct
                it[total] = r.total
                it[xp] = r.xp
                it[durationSec] = r.durationSec
                it[timestamp] = r.timestamp
            }
            accepted++
        }
        SyncResponse(accepted = accepted, duplicates = results.size - accepted)
    }

    suspend fun results(userId: Long): List<ResultDto> = dbQuery(db) {
        ResultsTable.selectAll()
            .where { ResultsTable.userId eq userId }
            .orderBy(ResultsTable.timestamp to SortOrder.ASC)
            .map {
                ResultDto(
                    clientId = it[ResultsTable.clientId],
                    lessonId = it[ResultsTable.lessonId],
                    exerciseType = it[ResultsTable.exerciseType],
                    correct = it[ResultsTable.correct],
                    total = it[ResultsTable.total],
                    xp = it[ResultsTable.xp],
                    durationSec = it[ResultsTable.durationSec],
                    timestamp = it[ResultsTable.timestamp],
                )
            }
    }
}
