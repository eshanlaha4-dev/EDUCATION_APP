package com.example.myapplication

import com.google.firebase.auth.FirebaseUser

fun FirebaseUser.displayNameOrFallback(): String {
    val name = displayName?.trim()
    if (!name.isNullOrEmpty()) return name

    val emailPrefix = email
        ?.substringBefore("@")
        ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    return emailPrefix?.takeIf { it.isNotBlank() } ?: "Learner"
}
