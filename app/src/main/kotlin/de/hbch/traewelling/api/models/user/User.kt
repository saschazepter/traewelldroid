package de.hbch.traewelling.api.models.user

import com.google.gson.annotations.SerializedName
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.status.StatusVisibility
import java.time.ZonedDateTime

data class User(
    @SerializedName("id") val id: Int,
    @SerializedName("displayName") val name: String,
    @SerializedName("username") val username: String,
    @SerializedName("profilePicture") val avatarUrl: String,
    @SerializedName("totalDistance") val distance: Int,
    @SerializedName("totalDuration") val duration: Int,
    @SerializedName("points") val points: Int,
    @SerializedName("mastodonUrl") val mastodonUrl: String?,
    @SerializedName("privateProfile") val privateProfile: Boolean,
    @SerializedName("home") var home: Station?,
    @SerializedName("language") val language: String?,
    @SerializedName("following") val following: Boolean,
    @SerializedName("followPending") val followRequestPending: Boolean,
    @SerializedName("muted") val muted: Boolean,
    @SerializedName("bio") val bio: String?,
    val defaultStatusVisibility: StatusVisibility?,
    val followedBy: Boolean,
    val pointsEnabled: Boolean? = null,
    val profileLinks: List<ProfileLink>? = null
) {
    val averageSpeed: Double
        get() = if (duration > 0) (distance / 1000.0) / (duration / 60.0) else 0.0

    val resolvedProfileLinks: List<ProfileLink>
        get() {
            val links = profileLinks.orEmpty().filter { it.url.isNotBlank() }
            val hasMastodonLink = links.any { it.type == ProfileLinkType.MASTODON }
            val normalizedUrls = links.map { normalizeUrlForComparison(it.url) }.toSet()
            val linkedMastodon = mastodonUrl?.trim()?.takeIf { it.isNotBlank() }
            return if (linkedMastodon != null && !hasMastodonLink && normalizeUrlForComparison(linkedMastodon) !in normalizedUrls) {
                links + ProfileLink(name = ProfileLinkType.MASTODON.apiValue, url = linkedMastodon)
            } else {
                links
            }
        }

    private fun normalizeUrlForComparison(url: String): String =
        url.trim().trimEnd('/').lowercase()
}

data class LightUser(
    @SerializedName("id") val id: Int,
    @SerializedName("displayName", alternate = ["name"]) val name: String,
    @SerializedName("username") val username: String,
    @SerializedName("profilePicture") val avatarUrl: String,
    @SerializedName("mastodon") val mastodonData: MastodonData?
)

data class MastodonData(
    @SerializedName("server") val instance: String,
    @SerializedName("user_id") val userId: Any
)

data class TrustedUser(
    val user: LightUser,
    val expiresAt: ZonedDateTime?
)

data class CreateTrustedUser(
    val userId: Int,
    val expiresAt: ZonedDateTime?
)
