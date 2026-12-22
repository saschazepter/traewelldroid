package de.hbch.traewelling.data.models

data class AppPreferences(
    val displayTagsInCard: Boolean = true,
    val displayJourneyNumber: Boolean = true,
    val displayDivergentStop: Boolean = true,
    val useSystemFont: Boolean = false,
    val customTagsEnabled: Boolean = false,
    val hashtag: String = "",
    val travelynxAutoCheckin: Boolean = false,
    val trwlAutoLogin: Boolean = true,
)