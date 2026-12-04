package de.hbch.traewelling.api.models.status

import de.hbch.traewelling.R

data class Tag(
    val key: String,
    val value: String,
    val visibility: StatusVisibility
) {
    val type: TagType
        get() = TagType.getTagType(key)
}

enum class TagType {
    TRAVEL_CLASS {
        override val icon = R.drawable.ic_travel_class
        override val title = R.string.tag_travel_class_title
        override val key = "trwl:travel_class"
        override val example = R.string.tag_travel_class_example
        override val ssDefaultValKey = "TAG_DEFAULT_TRAVEL_CLASS"
    },
    TICKET {
        override val icon = R.drawable.ic_ticket
        override val title = R.string.tag_ticket_title
        override val key = "trwl:ticket"
        override val example = R.string.tag_ticket_example
        override val ssDefaultValKey = "TAG_DEFAULT_TICKET"
    },
    COACH {
        override val icon = R.drawable.ic_coach
        override val title = R.string.tag_coach_title
        override val key = "trwl:wagon"
        override val example = R.string.tag_coach_example
    },
    SEAT {
        override val icon = R.drawable.ic_seat
        override val title = R.string.tag_seat_title
        override val key = "trwl:seat"
        override val example = R.string.tag_seat_example
        override val ssDefaultValKey = "TAG_DEFAULT_SEAT"
    },
    LOCOMOTIVE_CLASS {
        override val icon = R.drawable.ic_train
        override val title = R.string.tag_locomotive_class_title
        override val key = "trwl:locomotive_class"
        override val example = R.string.tag_locomotive_class_example
        override val ssDefaultValKey = "TAG_DEFAULT_LOCOMOTIVE_CLASS"
    },
    VEHICLE_NUMBER {
        override val icon = R.drawable.ic_vehicle_number
        override val title = R.string.tag_vehicle_number_title
        override val key = "trwl:vehicle_number"
        override val example = R.string.tag_vehicle_number_example
    },
    WAGON_CLASS {
        override val icon = R.drawable.ic_wagon_class
        override val title = R.string.tag_wagon_class_title
        override val key = "trwl:wagon_class"
        override val example = R.string.tag_wagon_class_example
        override val ssDefaultValKey = "TAG_DEFAULT_WAGON_CLASS"
    },
    STAFF_ROLE {
        override val icon = R.drawable.ic_business
        override val title = R.string.tag_staff_role_title
        override val key = "trwl:role"
        override val example = R.string.tag_staff_role_example
        override val ssDefaultValKey = "TAG_DEFAULT_ROLE"
    },
    PASSENGER_RIGHTS {
        override val icon = R.drawable.ic_passenger_claim
        override val title = R.string.tag_passenger_rights_title
        override val key = "trwl:passenger_rights"
        override val example = R.string.tag_passenger_rights_example
        override val ssDefaultValKey = "TAG_DEFAULT_PASSENGER_RIGHTS"
    },
    JOURNEY_NUMBER {
        override val icon = R.drawable.ic_route
        override val title = R.string.tag_journey_number_title
        override val key = "trwl:journey_number"
        override val example = R.string.tag_journey_number_example
    },
    PRICE {
        override val icon = R.drawable.ic_price
        override val title = R.string.tag_price_title
        override val key = "trwl:price"
        override val example = R.string.tag_price_example
        override val ssDefaultValKey = "TAG_DEFAULT_PRICE"
    },
    SOCIAL_STATUS {
        override val icon = R.drawable.ic_face
        override val title = R.string.tag_social_status_title
        override val key = "trwl:social_status"
        override val example = R.string.please_select
        override val allowedValues = mapOf(
            "open" to R.string.tag_social_status_value_open,
            "open_find_me" to R.string.tag_social_status_value_open_find_me,
            "open_lets_hang" to R.string.tag_social_status_value_open_lets_hang,
            "do_not_disturb" to R.string.tag_social_status_value_do_not_disturb,
            "unknown" to R.string.unknown
        )
    },
    CUSTOM {
        override val icon = R.drawable.ic_tag
        override val title = R.string.tag_custom_title
        override val key = null
        override val example: Int? = null
    };

    abstract val icon: Int
    abstract val title: Int
    abstract val key: String?
    abstract val example: Int?
    open val allowedValues: Map<String, Int>? = null
    open val ssDefaultValKey: String? = null

    companion object {
        fun getTagType(key: String?): TagType = entries.firstOrNull { it.key == key } ?: CUSTOM
    }
}