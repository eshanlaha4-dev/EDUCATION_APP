package com.example.myapplication

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppUiPreferences(
    val isDarkMode: Boolean = false,
    val lastSeenQuoteDate: String = "",
    val selectedCourseFilter: String = CourseViewFilter.All.name
)

data class UserProfileData(
    val name: String = "",
    val email: String = "",
    val phone: String = "+91 0000000000",
    val profileImageUri: String = ""
)

data class QuizAttemptRecord(
    val attemptId: String = "",
    val subject: String = "",
    val examTitle: String = "",
    val correctAnswers: Int = 0,
    val totalQuestions: Int = 1,
    val scorePercent: Int = 0,
    val status: String = "Needs Practice",
    val lastUpdated: String = "",
    val submittedAt: Long = 0L
)

data class UserLearningState(
    val hasRemoteData: Boolean = false,
    val profile: UserProfileData = UserProfileData(),
    val wishlistCourses: Set<String> = emptySet(),
    val enrolledCourses: Set<String> = emptySet(),
    val downloadedResources: List<String> = emptyList(),
    val quizHistory: List<QuizAttemptRecord> = emptyList()
)

private object PreferenceKeys {
    val darkMode = booleanPreferencesKey("dark_mode")
    val lastSeenQuoteDate = stringPreferencesKey("last_seen_quote_date")
    val selectedCourseFilter = stringPreferencesKey("selected_course_filter")
}

private val Context.appPreferencesDataStore by preferencesDataStore(name = "education_hub_preferences")

object AppPreferencesRepository {
    fun observe(context: Context): Flow<AppUiPreferences> =
        context.appPreferencesDataStore.data.map { preferences ->
            AppUiPreferences(
                isDarkMode = preferences[PreferenceKeys.darkMode] ?: false,
                lastSeenQuoteDate = preferences[PreferenceKeys.lastSeenQuoteDate] ?: "",
                selectedCourseFilter = preferences[PreferenceKeys.selectedCourseFilter] ?: CourseViewFilter.All.name
            )
        }

    suspend fun setDarkMode(context: Context, value: Boolean) {
        context.appPreferencesDataStore.edit { preferences ->
            preferences[PreferenceKeys.darkMode] = value
        }
    }

    suspend fun setLastSeenQuoteDate(context: Context, value: String) {
        context.appPreferencesDataStore.edit { preferences ->
            preferences[PreferenceKeys.lastSeenQuoteDate] = value
        }
    }

    suspend fun setSelectedCourseFilter(context: Context, filter: CourseViewFilter) {
        context.appPreferencesDataStore.edit { preferences ->
            preferences[PreferenceKeys.selectedCourseFilter] = filter.name
        }
    }
}

object UserLearningRepository {
    private fun userRoot(database: DatabaseReference, userId: String): DatabaseReference =
        database.child("appUsers").child(userId)

    fun observeUserState(
        database: DatabaseReference,
        userId: String,
        onStateChange: (UserLearningState) -> Unit,
        onError: (String) -> Unit
    ): ValueEventListener {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val profile = snapshot.child("profile").getValue(UserProfileData::class.java) ?: UserProfileData()
                val wishlist = snapshot.child("wishlistCourses").children.mapNotNull { it.getValue(String::class.java) }.toSet()
                val enrolled = snapshot.child("enrolledCourses").children.mapNotNull { it.getValue(String::class.java) }.toSet()
                val downloaded = snapshot.child("downloadedResources").children.mapNotNull { it.getValue(String::class.java) }
                val quizHistory = snapshot.child("quizHistory").children.mapNotNull { child ->
                    child.getValue(QuizAttemptRecord::class.java)?.copy(attemptId = child.key ?: "")
                }.sortedByDescending { it.submittedAt }

                onStateChange(
                    UserLearningState(
                        hasRemoteData = snapshot.exists(),
                        profile = profile,
                        wishlistCourses = wishlist,
                        enrolledCourses = enrolled,
                        downloadedResources = downloaded,
                        quizHistory = quizHistory
                    )
                )
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }

        userRoot(database, userId).addValueEventListener(listener)
        return listener
    }

    fun removeObserver(database: DatabaseReference, userId: String, listener: ValueEventListener) {
        userRoot(database, userId).removeEventListener(listener)
    }

    fun saveUserProfile(
        database: DatabaseReference,
        userId: String,
        profile: UserProfileData
    ) {
        userRoot(database, userId).child("profile").setValue(profile)
    }

    fun saveCollections(
        database: DatabaseReference,
        userId: String,
        wishlistCourses: Set<String>,
        enrolledCourses: Set<String>,
        downloadedResources: List<String>
    ) {
        userRoot(database, userId).updateChildren(
            mapOf(
                "wishlistCourses" to wishlistCourses.toList(),
                "enrolledCourses" to enrolledCourses.toList(),
                "downloadedResources" to downloadedResources
            )
        )
    }

    fun saveQuizAttempt(
        database: DatabaseReference,
        userId: String,
        attempt: QuizAttemptRecord
    ) {
        val quizRoot = userRoot(database, userId).child("quizHistory")
        val attemptId = attempt.attemptId.ifBlank { quizRoot.push().key ?: attempt.submittedAt.toString() }
        quizRoot.child(attemptId).setValue(attempt.copy(attemptId = attemptId))
    }
}
