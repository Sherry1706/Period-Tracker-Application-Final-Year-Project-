package com.example.periodtrackingapp
data class PeriodLogDoc(

    // The date this log entry is for, stored as "yyyy-MM-dd" (e.g. "2025-03-15")
    // Default is empty string — Firestore requires all fields to have defaults for deserialization
    val date: String = "",

    // A list of flow selections (e.g. ["Heavy", "Medium"]) — can be empty
    val flow: List<String> = emptyList(),

    // A list of mood selections (e.g. ["Happy", "Calm"]) — can be empty
    val mood: List<String> = emptyList(),

    // A list of symptom selections (e.g. ["Cramps", "Headache"]) — can be empty
    val symptoms: List<String> = emptyList(),

    // A list of physical activity selections (e.g. ["Walking", "Yoga"]) — can be empty
    val physicalActivity: List<String> = emptyList(),

    // How many hours the user slept — stored as Long to match Firestore's integer type
    val sleepHours: Long = 8L,

    // The Unix timestamp (milliseconds) of when this log was saved
    val savedAt: Long = 0L
)