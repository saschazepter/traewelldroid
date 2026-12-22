package de.hbch.traewelling.api.models.status

import de.hbch.traewelling.api.models.station.Area
import de.hbch.traewelling.api.models.station.StationIdentifier
import de.hbch.traewelling.api.models.station.StationIdentifierType
import de.hbch.traewelling.api.models.trip.DataSource
import de.hbch.traewelling.api.models.trip.MotisTravelType
import de.hbch.traewelling.api.models.trip.ProductType
import java.time.ZonedDateTime

data class StatusV2(
    val id: String,
    val body: StatusBodyV2?,
    val business: StatusBusiness,
    val visibility: StatusVisibility,
    val likes: StatusLikesV2,
    val trip: TripV2,
    val origin: StopoverV2,
    val destination: StopoverV2,
    val distance: Int,
    val duration: Int,
    val points: Int,
    val manualDeparture: ZonedDateTime?,
    val manualArrival: ZonedDateTime?,
    val client: ApiClient?,
    val event: EventV2?,
    val user: LightUserV2,
    val createdBy: LightUserV2?,
    val tags: List<StatusTagV2>,
    val moderation: StatusModerationV2?,
    val createdAt: ZonedDateTime,
) {
    val isTraewelldroidCheckIn: Boolean
        get() = client?.id == 43

    val isCreatedByOtherUser: Boolean
        get() = (createdBy != null) && (createdBy.id != user.id)
}

data class StatusBodyV2(
    val text: String,
    val mentions: List<MentionV2>
)

data class MentionV2(
    val user: LightUserV2,
    val offset: Int,
    val length: Int
)

data class StatusLikesV2(
    val count: Int,
    val liked: Boolean,
    val likable: Boolean
)

data class StatusModerationV2(
    val notes: String?,
    val lockVisibility: Boolean,
    val hideBody: Boolean
) {
    val hasActiveNotice: Boolean
        get() = lockVisibility || hideBody || !notes.isNullOrBlank()
}

data class TripV2(
    val id: String,
    val sourceTripId: String?,
    val feed: String?,
    val routeId: String?,
    val category: ProductType?,
    val mode: MotisTravelType?,
    val lineName: String,
    val routeColor: String?,
    val routeTextColor: String?,
    val journeyNumber: Int?,
    val origin: StationV2,
    val destination: StationV2,
    val operator: OperatorV2?,
    val dataSource: DataSource?
)

data class StopoverV2(
    val id: String,
    val station: StationV2,
    val latitude: Double?,
    val longitude: Double?,
    val arrival: StopoverEventV2?,
    val departure: StopoverEventV2?,
    val cancelled: Boolean
)

data class StopoverEventV2(
    val time: StopoverTimeV2,
    val platform: StopoverPlatformV2
)

data class StopoverTimeV2(
    val planned: ZonedDateTime?,
    val real: ZonedDateTime?
)

data class StopoverPlatformV2(
    val planned: String?,
    val real: String?
)

data class StationV2(
    val id: String,
    val name: String,
    val latitude: Double?,
    val longitude: Double?,
    val timeOffset: Int?,
    val areas: List<Area>?,
    val identifiers: List<StationIdentifier>?
) {
    val rl100: String?
        get() = identifiers?.firstOrNull { it.safeType == StationIdentifierType.DE_RL100 }?.identifier
}

data class OperatorV2(
    val type: String?,
    val id: String,
    val name: String,
    val identifiers: List<OperatorIdentifierV2>?
)

data class OperatorIdentifierV2(
    val type: String,
    val identifier: String,
    val name: String?
)

data class EventV2(
    val id: String,
    val name: String,
    val slug: String,
    val hashtag: String?,
    val host: String?,
    val url: String?,
    val begin: String?,
    val end: String?,
    val isPride: Boolean,
    val station: StationV2?,
    val totalDistance: Int?,
    val totalDuration: Int?
)

data class LightUserV2(
    val id: String,
    val displayName: String,
    val username: String,
    val pictureUrl: String,
    val links: List<ProfileLinkV2>?
)

data class ProfileLinkV2(
    val name: String,
    val url: String
)

data class StatusTagV2(
    val key: String,
    val value: String,
    val visibility: Int
)
