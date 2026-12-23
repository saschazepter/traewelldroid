package de.hbch.traewelling.data.models

import de.hbch.traewelling.widget.models.WidgetStationsState

data class AppState(
    val checkInCount: Int = 0,
    val widgetStationState: WidgetStationsState = WidgetStationsState(emptyList()),
)
