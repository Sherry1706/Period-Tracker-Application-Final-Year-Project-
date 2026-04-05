package com.example.periodtrackingapp

import android.content.Context
import android.content.SharedPreferences // the key-value local storage system

object UserPrefsManager {

    // Returns the ID of the currently logged-in user from a separate prefs file
    private fun getCurrentUserId(context: Context): String {
        // Opens a separate SharedPreferences file just for session tracking
        val sessionPrefs = context.getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        return sessionPrefs.getString("loggedInUser", "guest") ?: "guest"  // Reads the "loggedInUser" key; defaults to "guest" if not set
    }
    fun getUserPrefs(context: Context): SharedPreferences { // Returns the SharedPreferences file scoped to the current user
        // Creates a unique file name using the user ID (e.g. "PeriodTracking_abc123")
        // This ensures User A's data is completely separate from User B's data
        return context.getSharedPreferences(
            "PeriodTracking_${getCurrentUserId(context)}", // Unique per user
            Context.MODE_PRIVATE // Only this app can access this file
        )
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// FILE: UserPrefsManager.kt
// PURPOSE: Provides user-specific SharedPreferences so different users on the
//          same device never share period data.
// ─────────────────────────────────────────────────────────────────────────────