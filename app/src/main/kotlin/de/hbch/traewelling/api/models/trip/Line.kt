package de.hbch.traewelling.api.models.trip

import androidx.compose.ui.graphics.Color
import com.google.gson.annotations.SerializedName
import de.hbch.traewelling.R
import de.hbch.traewelling.theme.PolylineColor

data class Line(
    @SerializedName("type") val type: String,
    @SerializedName("id") val id: String,
    @SerializedName("fahrtNr") val journeyNumber: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("product") val product: ProductType?,
    @SerializedName("mode") val travelType: MotisTravelType?,
    @SerializedName("color") val lineColor: String?,
    @SerializedName("textColor") val textColor: String?
) {
    val safeProductType get() = product ?: ProductType.UNKNOWN
}

@Suppress("unused")
enum class ProductType {
    @SerializedName("all")
    ALL {
        override val selectable = false
    },
    @SerializedName("ferry")
    FERRY {
        override val icon = R.drawable.ic_ferry
        override val text = R.string.product_type_ferry
        override val routeMapColor = Color(0xFF00897B)
    },
    @SerializedName("taxi")
    TAXI {
        override val icon = R.drawable.ic_taxi
        override val text = R.string.product_type_taxi
        override val routeMapColor = Color(0xFFC0CA33)
    },
    @SerializedName("bus")
    BUS {
        override val icon = R.drawable.ic_bus
        override val text = R.string.product_type_bus
        override val routeMapColor = Color(0xFF8E24AA)
    },
    @SerializedName("suburban")
    SUBURBAN {
        override val icon = R.drawable.ic_suburban
        override val text = R.string.product_type_suburban
        override val routeMapColor = Color(0xFF43A047)
    },
    @SerializedName("subway")
    SUBWAY {
        override val icon = R.drawable.ic_subway
        override val text = R.string.product_type_subway
        override val routeMapColor = Color(0xFF00ACC1)
    },
    @SerializedName("tram")
    TRAM {
        override val icon = R.drawable.ic_tram
        override val text = R.string.product_type_tram
        override val routeMapColor = Color(0xFFD81B60)
    },
    // RE, RB, RS
    @SerializedName("regional")
    REGIONAL {
        override val text = R.string.product_type_regional
        override val routeMapColor = Color(0xFF1E88E5)
    },
    // IRE, IR
    @SerializedName("regionalExp")
    REGIONAL_EXPRESS {
        override val text = R.string.product_type_regional_express
        override val routeMapColor = Color(0xFF5E35B1)
    },
    // ICE, ECE
    @SerializedName("nationalExpress")
    NATIONAL_EXPRESS {
        override val text = R.string.product_type_national_express
        override val routeMapColor = Color(0xFFE53935)
    },
    // IC, EC
    @SerializedName("national")
    NATIONAL {
        override val text = R.string.product_type_national
        override val routeMapColor = Color(0xFFFB8C00)
    },
    @SerializedName("plane")
    PLANE {
        override val icon = R.drawable.ic_plane
        override val text = R.string.product_type_plane
        override val routeMapColor = Color(0xFFFFB300)
    },
    @SerializedName("freightTrain")
    FREIGHT_TRAIN {
        override val icon = R.drawable.ic_package
        override val text = R.string.product_type_freight_train
        override val routeMapColor = Color(0xFF6D4C41)
    },
    LONG_DISTANCE {
        override val text = R.string.product_type_national_express
        override val selectable = false
    },
    UNKNOWN {
        override val icon = R.drawable.ic_unknown
        override val text = R.string.unknown
        override val selectable = false
    };

    open val icon = R.drawable.ic_train
    open val text = R.string.product_type_bus
    open val selectable = true
    open val routeMapColor: Color get() = PolylineColor
}
