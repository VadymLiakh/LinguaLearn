package ua.kpi.lingualearn.server.repository

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import ua.kpi.lingualearn.server.db.UsersTable
import ua.kpi.lingualearn.server.db.dbQuery
import ua.kpi.lingualearn.shared.UserDto

data class UserRecord(val user: UserDto, val passwordHash: String)

class UserRepository(private val db: Database) {

    suspend fun create(email: String, passwordHash: String, displayName: String): UserDto = dbQuery(db) {
        val now = System.currentTimeMillis()
        val id = UsersTable.insertAndGetId {
            it[UsersTable.email] = email
            it[UsersTable.passwordHash] = passwordHash
            it[UsersTable.displayName] = displayName
            it[createdAt] = now
        }.value
        UserDto(id, email, displayName, now)
    }

    suspend fun findByEmail(email: String): UserRecord? = dbQuery(db) {
        UsersTable.selectAll().where { UsersTable.email eq email }.singleOrNull()?.let {
            UserRecord(it.toUser(), it[UsersTable.passwordHash])
        }
    }

    suspend fun findById(id: Long): UserDto? = dbQuery(db) {
        UsersTable.selectAll().where { UsersTable.id eq id }.singleOrNull()?.toUser()
    }

    private fun ResultRow.toUser() = UserDto(
        id = this[UsersTable.id].value,
        email = this[UsersTable.email],
        displayName = this[UsersTable.displayName],
        createdAt = this[UsersTable.createdAt],
    )
}
