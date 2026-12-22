package de.hbch.traewelling.data.models

import kotlinx.serialization.Serializable

@Serializable
data class TagDefaultValues(
    val travelClass: List<String> = emptyList(),
    val ticket: List<String> = emptyList(),
    val seat: List<String> = emptyList(),
    val locomotiveClass: List<String> = emptyList(),
    val wagonClass: List<String> = emptyList(),
    val staffRole: List<String> = emptyList(),
    val passengerRights: List<String> = emptyList(),
    val price: List<String> = emptyList()
) {
    enum class Field {
        TRAVEL_CLASS,
        TICKET,
        SEAT,
        LOCOMOTIVE_CLASS,
        WAGON_CLASS,
        STAFF_ROLE,
        PASSENGER_RIGHTS,
        PRICE
    }

    fun valuesFor(field: Field): List<String> = when (field) {
        Field.TRAVEL_CLASS -> travelClass
        Field.TICKET -> ticket
        Field.SEAT -> seat
        Field.LOCOMOTIVE_CLASS -> locomotiveClass
        Field.WAGON_CLASS -> wagonClass
        Field.STAFF_ROLE -> staffRole
        Field.PASSENGER_RIGHTS -> passengerRights
        Field.PRICE -> price
    }

    fun withValues(field: Field, values: List<String>): TagDefaultValues = when (field) {
        Field.TRAVEL_CLASS -> copy(travelClass = values)
        Field.TICKET -> copy(ticket = values)
        Field.SEAT -> copy(seat = values)
        Field.LOCOMOTIVE_CLASS -> copy(locomotiveClass = values)
        Field.WAGON_CLASS -> copy(wagonClass = values)
        Field.STAFF_ROLE -> copy(staffRole = values)
        Field.PASSENGER_RIGHTS -> copy(passengerRights = values)
        Field.PRICE -> copy(price = values)
    }
}
