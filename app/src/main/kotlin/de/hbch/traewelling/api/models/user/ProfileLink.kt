package de.hbch.traewelling.api.models.user

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.google.gson.annotations.SerializedName
import de.hbch.traewelling.R
import java.net.URI

data class ProfileLink(
    @SerializedName("name") val name: String,
    @SerializedName("url") val url: String
) {
    val type: ProfileLinkType
        get() = ProfileLinkType.fromApiValue(name)

    fun displayHost(): String {
        val trimmed = url.trim()
        return runCatching {
            val uri = URI(trimmed)
            val host = uri.host?.removePrefix("www.") ?: return@runCatching fallbackHost(trimmed)
            val path = uri.path?.trimEnd('/').orEmpty()
            if (path.isNotEmpty() && path.length <= 20) "$host$path" else host
        }.getOrDefault(fallbackHost(trimmed))
    }

    private fun fallbackHost(raw: String): String =
        raw.removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .trimEnd('/')
}

enum class ProfileLinkType(
    val apiValue: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val placeholderUrl: String
) {
    WEBSITE(
        apiValue = "website",
        labelRes = R.string.profile_link_website,
        iconRes = R.drawable.ic_public,
        placeholderUrl = "https://example.com"
    ),
    MASTODON(
        apiValue = "mastodon",
        labelRes = R.string.profile_link_mastodon,
        iconRes = R.drawable.ic_mastodon,
        placeholderUrl = "https://mastodon.social/@user"
    ),
    BLUESKY(
        apiValue = "bluesky",
        labelRes = R.string.profile_link_bluesky,
        iconRes = R.drawable.ic_bluesky,
        placeholderUrl = "https://bsky.app/profile/user"
    ),
    GITHUB(
        apiValue = "github",
        labelRes = R.string.profile_link_github,
        iconRes = R.drawable.ic_github,
        placeholderUrl = "https://github.com/user"
    ),
    INSTAGRAM(
        apiValue = "instagram",
        labelRes = R.string.profile_link_instagram,
        iconRes = R.drawable.ic_instagram,
        placeholderUrl = "https://instagram.com/user"
    ),
    FACEBOOK(
        apiValue = "facebook",
        labelRes = R.string.profile_link_facebook,
        iconRes = R.drawable.ic_facebook,
        placeholderUrl = "https://facebook.com/user"
    ),
    TIKTOK(
        apiValue = "tiktok",
        labelRes = R.string.profile_link_tiktok,
        iconRes = R.drawable.ic_tiktok,
        placeholderUrl = "https://tiktok.com/@user"
    ),
    UNKNOWN(
        apiValue = "website",
        labelRes = R.string.profile_link_website,
        iconRes = R.drawable.ic_public,
        placeholderUrl = "https://example.com"
    );

    companion object {
        val selectableEntries: List<ProfileLinkType> = entries.filter { it != UNKNOWN }

        fun fromApiValue(value: String?): ProfileLinkType =
            selectableEntries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}
