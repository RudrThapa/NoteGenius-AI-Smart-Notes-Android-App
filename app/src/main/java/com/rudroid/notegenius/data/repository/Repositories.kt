package com.rudroid.notegenius.data.repository

import android.content.SharedPreferences
import com.rudroid.notegenius.data.local.NoteDao
import com.rudroid.notegenius.data.local.NoteEntity
import com.rudroid.notegenius.data.local.UserSession
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.util.UUID

class AuthRepository(
    private val preferences: SharedPreferences
) {
    fun currentUser(): UserSession? {
        if (!preferences.getBoolean(KEY_LOGGED_IN, false)) return null

        val email = preferences.getString(KEY_EMAIL, null) ?: return null

        return UserSession(
            userId = preferences.getString(KEY_USER_ID, null).orEmpty(),
            email = email,
            username = preferences.getString(KEY_USERNAME, email.substringBefore("@"))
                ?: email.substringBefore("@")
        )
    }

    fun signUp(
        email: String,
        password: String,
        username: String
    ): Result<UserSession> {
        if (!email.contains("@") || password.length < 6) {
            return Result.failure(
                IllegalArgumentException(
                    "Use a valid email and a password of at least 6 characters."
                )
            )
        }

        return saveSession(
            email = email,
            password = password,
            username = username.ifBlank { email.substringBefore("@") }
        )
    }

    fun login(
        email: String,
        password: String
    ): Result<UserSession> {
        val savedEmail = preferences.getString(KEY_EMAIL, null)
        val savedPassword = preferences.getString(KEY_PASSWORD, null)

        if (savedEmail != email || savedPassword != hash(password)) {
            return Result.failure(
                IllegalArgumentException("Invalid email or password.")
            )
        }

        preferences.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()

        val user = currentUser()
            ?: return Result.failure(
                IllegalStateException("User session could not be restored.")
            )

        return Result.success(user)
    }



    fun logout() {
        preferences.edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .apply()
    }

    private fun saveSession(
        email: String,
        password: String,
        username: String
    ): Result<UserSession> {
        val session = UserSession(
            userId = UUID.randomUUID().toString(),
            email = email,
            username = username
        )

        preferences.edit()
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_EMAIL, email)
            .putString(KEY_USERNAME, username)
            .putString(KEY_PASSWORD, hash(password))
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()

        return Result.success(session)
    }

    private fun hash(value: String): String {
        val bytes = MessageDigest
            .getInstance("SHA-256")
            .digest(value.toByteArray())

        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val KEY_LOGGED_IN = "logged_in"
    }
}

class NoteRepository(
    private val dao: NoteDao
) {
    fun observeNotes(search: String): Flow<List<NoteEntity>> {
        return if (search.isBlank()) {
            dao.observeNotes()
        } else {
            dao.searchNotes(search.trim())
        }
    }

    suspend fun getNote(id: Int): NoteEntity? {
        return dao.getNote(id)
    }

    suspend fun save(note: NoteEntity): NoteEntity {
        val id = dao.upsert(note)
        return if (note.noteId == 0) {
            note.copy(noteId = id.toInt())
        } else {
            note
        }
    }

    suspend fun delete(note: NoteEntity) {
        dao.delete(note)
    }
}
