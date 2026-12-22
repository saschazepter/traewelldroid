package de.hbch.traewelling.data.models

data class AppPreferences(
    val displayTagsInCard: Boolean = true,
    val displayJourneyNumber: Boolean = true,
    val displayDivergentStop: Boolean = true,
    val useSystemFont: Boolean = false,
    val customTagsEnabled: Boolean = false,
) {
    companion object {
        fun getDefaultInstance(): AppPreferences {
            return AppPreferences(
                displayTagsInCard = true,
                displayJourneyNumber = true,
                displayDivergentStop = true,
                useSystemFont = false,
                customTagsEnabled = false
            )
        }
    }
}