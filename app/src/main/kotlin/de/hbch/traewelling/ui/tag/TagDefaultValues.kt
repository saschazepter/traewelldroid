package de.hbch.traewelling.ui.tag

import de.hbch.traewelling.api.models.status.TagType
import de.hbch.traewelling.data.models.TagDefaultValues

fun TagType.defaultValuesField(): TagDefaultValues.Field? = when (this) {
    TagType.TRAVEL_CLASS -> TagDefaultValues.Field.TRAVEL_CLASS
    TagType.TICKET -> TagDefaultValues.Field.TICKET
    TagType.SEAT -> TagDefaultValues.Field.SEAT
    TagType.LOCOMOTIVE_CLASS -> TagDefaultValues.Field.LOCOMOTIVE_CLASS
    TagType.WAGON_CLASS -> TagDefaultValues.Field.WAGON_CLASS
    TagType.STAFF_ROLE -> TagDefaultValues.Field.STAFF_ROLE
    TagType.PASSENGER_RIGHTS -> TagDefaultValues.Field.PASSENGER_RIGHTS
    TagType.PRICE -> TagDefaultValues.Field.PRICE
    TagType.COACH,
    TagType.VEHICLE_NUMBER,
    TagType.JOURNEY_NUMBER,
    TagType.SOCIAL_STATUS,
    TagType.CUSTOM -> null
}
