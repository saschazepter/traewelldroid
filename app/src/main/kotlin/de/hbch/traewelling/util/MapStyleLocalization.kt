package de.hbch.traewelling.util

import java.io.IOException
import java.time.Instant as JavaInstant
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.contentOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.maplibre.compose.resource.MapResourceError
import org.maplibre.compose.resource.MapResourceKind
import org.maplibre.compose.resource.MapResourceLoad
import org.maplibre.compose.resource.MapResourceProvider

internal const val MAP_STYLE_URL_PREFIX = "https://app.traewelldroid.de/assets/map_styles/"
private const val MAP_STYLE_LANG_QUERY_PARAM = "lang"
private val LANGUAGE_CODE_REGEX = Regex("^[a-z]{2,3}$")

internal fun normalizeMapStyleLanguage(languageTag: String?): String? {
    val rawPrimary = languageTag
        ?.trim()
        ?.substringBefore('-')
        ?.substringBefore('_')
        ?.lowercase()
        ?: return null

    val mapped = when (rawPrimary) {
        "iw" -> "he"
        "in" -> "id"
        "ji" -> "yi"
        else -> rawPrimary
    }
    return mapped.takeIf { LANGUAGE_CODE_REGEX.matches(it) }
}

internal fun buildLocalizedMapStyleUrl(baseUrl: String, languageTag: String?): String {
    val normalizedLang = normalizeMapStyleLanguage(languageTag) ?: return baseUrl
    val parsed = baseUrl.toHttpUrlOrNull() ?: return "$baseUrl?$MAP_STYLE_LANG_QUERY_PARAM=$normalizedLang"
    return parsed.newBuilder()
        .setQueryParameter(MAP_STYLE_LANG_QUERY_PARAM, normalizedLang)
        .build()
        .toString()
}


internal fun localizeMapStyleJson(styleJson: String, languageTag: String?): String {
    val lang = normalizeMapStyleLanguage(languageTag) ?: return styleJson
    val root = Json.parseToJsonElement(styleJson) as? JsonObject ?: return styleJson
    val layers = root["layers"] as? JsonArray ?: return styleJson

    val preferredNameFields = buildList {
        add("name:$lang")
        if (lang == "nb" || lang == "nn") {
            add("name:no")
        }
    }

    var modified = false
    val updatedLayers = JsonArray(
        layers.map { layerElement ->
            val layer = layerElement as? JsonObject ?: return@map layerElement
            val layout = layer["layout"] as? JsonObject ?: return@map layerElement
            val textField = layout["text-field"] as? JsonArray ?: return@map layerElement

            val updatedTextField = localizeTextFieldExpression(textField, preferredNameFields)
            if (updatedTextField === textField) {
                layerElement
            } else {
                modified = true
                val updatedLayout = JsonObject(layout + ("text-field" to updatedTextField))
                JsonObject(layer + ("layout" to updatedLayout))
            }
        }
    )

    if (!modified) return styleJson
    return JsonObject(root + ("layers" to updatedLayers)).toString()
}

private fun localizeTextFieldExpression(
    expression: JsonArray,
    preferredNameFields: List<String>,
): JsonArray {
    if (!containsGetField(expression, "name_en")) {
        return expression
    }

    val bilingualSeparator = extractOpenFreeMapBilingualSeparator(expression)
    if (bilingualSeparator != null) {
        return buildLocalizedBilingualTextField(preferredNameFields, bilingualSeparator)
    }

    return replaceNameEnExpressions(expression, preferredNameFields) as? JsonArray ?: expression
}

private fun containsGetField(element: JsonElement, fieldName: String): Boolean {
    if (element !is JsonArray) return false
    if (isGetField(element, fieldName)) return true
    return element.any { containsGetField(it, fieldName) }
}

private fun isGetField(element: JsonElement, fieldName: String): Boolean {
    val array = element as? JsonArray ?: return false
    return array.size == 2 &&
        array[0].stringOrNull() == "get" &&
        array[1].stringOrNull() == fieldName
}

private fun extractOpenFreeMapBilingualSeparator(expression: JsonArray): String? {
    if (expression.size != 4 || expression[0].stringOrNull() != "case") return null

    val condition = expression[1] as? JsonArray ?: return null
    val isHasNonLatin = condition.size == 2 &&
        condition[0].stringOrNull() == "has" &&
        condition[1].stringOrNull() == "name:nonlatin"
    if (!isHasNonLatin) return null

    val nonLatinBranch = expression[2] as? JsonArray ?: return null
    val isLatinNonLatinConcat = nonLatinBranch.size == 4 &&
        nonLatinBranch[0].stringOrNull() == "concat" &&
        isGetField(nonLatinBranch[1], "name:latin") &&
        isGetField(nonLatinBranch[3], "name:nonlatin")
    if (!isLatinNonLatinConcat) return null

    return nonLatinBranch[2].stringOrNull()
}

private fun buildLocalizedBilingualTextField(
    preferredNameFields: List<String>,
    separator: String,
): JsonArray {
    val localizedLatinOrNative = buildCoalesceExpression(
        preferredNameFields + listOf("name:latin", "name:nonlatin")
    )
    val localizedFallback = buildCoalesceExpression(preferredNameFields + "name")

    return buildJsonArray {
        add(JsonPrimitive("case"))
        add(
            buildJsonArray {
                add(JsonPrimitive("has"))
                add(JsonPrimitive("name:nonlatin"))
            }
        )
        add(
            buildJsonArray {
                add(JsonPrimitive("case"))
                add(
                    buildJsonArray {
                        add(JsonPrimitive("=="))
                        add(localizedLatinOrNative)
                        add(getFieldExpression("name:nonlatin"))
                    }
                )
                add(getFieldExpression("name:nonlatin"))
                add(
                    buildJsonArray {
                        add(JsonPrimitive("concat"))
                        add(localizedLatinOrNative)
                        add(JsonPrimitive(separator))
                        add(getFieldExpression("name:nonlatin"))
                    }
                )
            }
        )
        add(localizedFallback)
    }
}

private fun replaceNameEnExpressions(
    element: JsonElement,
    preferredNameFields: List<String>,
): JsonElement {
    if (element !is JsonArray) return element

    // Replace ["coalesce", ["get", "name_en"], ["get", "name"]] directly
    if (
        element.size == 3 &&
        element[0].stringOrNull() == "coalesce" &&
        isGetField(element[1], "name_en") &&
        isGetField(element[2], "name")
    ) {
        return buildCoalesceExpression(preferredNameFields + "name")
    }

    if (isGetField(element, "name_en")) {
        return buildCoalesceExpression(preferredNameFields + "name")
    }

    return JsonArray(element.map { replaceNameEnExpressions(it, preferredNameFields) })
}

private fun buildCoalesceExpression(fields: List<String>): JsonArray = buildJsonArray {
    add(JsonPrimitive("coalesce"))
    fields.forEach { field ->
        add(getFieldExpression(field))
    }
}

private fun getFieldExpression(fieldName: String): JsonArray = buildJsonArray {
    add(JsonPrimitive("get"))
    add(JsonPrimitive(fieldName))
}

private fun JsonElement.stringOrNull(): String? =
    (this as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull


fun createLocalizedMapStyleResourceProvider(
    userAgent: String,
    httpClient: OkHttpClient = OkHttpClient(),
): MapResourceProvider = MapResourceProvider(
    accepts = { request ->
        (request.kind == MapResourceKind.Style || request.kind == MapResourceKind.Unknown) &&
            request.url.startsWith(MAP_STYLE_URL_PREFIX)
    },
    load = { request ->
        if (request.loadingMethod == org.maplibre.compose.resource.MapResourceLoadRequest.LoadingMethod.CacheOnly) {
            return@MapResourceProvider MapResourceLoad.Failed(
                reason = MapResourceError.Connection,
                message = "Map style not available in cache",
            )
        }

        val parsedUrl = request.url.toHttpUrlOrNull()
            ?: return@MapResourceProvider MapResourceLoad.Failed(
                reason = MapResourceError.Other,
                message = "Invalid map style URL: ${request.url}",
            )

        val language = parsedUrl.queryParameter(MAP_STYLE_LANG_QUERY_PARAM)
        val upstreamUrl = parsedUrl.newBuilder()
            .removeAllQueryParameters(MAP_STYLE_LANG_QUERY_PARAM)
            .build()

        val httpRequest = Request.Builder()
            .url(upstreamUrl)
            .header("User-Agent", userAgent)
            .apply {
                request.priorEtag?.let { header("If-None-Match", it) }
                request.priorModified?.let { header("If-Modified-Since", formatHttpDate(it)) }
            }
            .build()

        try {
            httpClient.newCall(httpRequest).awaitResponse().use { response ->
                val modified = response.header("Last-Modified")?.let(::parseHttpDate)
                val expires = parseCacheExpiry(response)
                val mustRevalidate = response.cacheControl.mustRevalidate || response.cacheControl.noCache

                when (response.code) {
                    304 -> MapResourceLoad.NotModified(
                        modified = modified,
                        expires = expires,
                    )

                    in 200..299 -> {
                        val rawJson = response.body?.string()
                            ?: return@MapResourceProvider MapResourceLoad.Failed(
                                reason = MapResourceError.Other,
                                message = "Empty map style response body",
                                modified = modified,
                                expires = expires,
                            )
                        val localizedJson = runCatching {
                            localizeMapStyleJson(rawJson, language)
                        }.getOrElse { rawJson }

                        MapResourceLoad.Bytes(
                            bytes = localizedJson.toByteArray(Charsets.UTF_8),
                            etag = response.header("ETag"),
                            mustRevalidate = mustRevalidate,
                            modified = modified,
                            expires = expires,
                        )
                    }

                    404 -> MapResourceLoad.Failed(
                        reason = MapResourceError.NotFound,
                        message = "HTTP 404",
                        modified = modified,
                        expires = expires,
                    )

                    429 -> MapResourceLoad.Failed(
                        reason = MapResourceError.RateLimit,
                        message = "HTTP 429",
                        retryAfter = parseRetryAfter(response),
                        modified = modified,
                        expires = expires,
                    )

                    in 500..599 -> MapResourceLoad.Failed(
                        reason = MapResourceError.Server,
                        message = "HTTP ${response.code}",
                        modified = modified,
                        expires = expires,
                    )

                    else -> MapResourceLoad.Failed(
                        reason = MapResourceError.Other,
                        message = "HTTP ${response.code}",
                        modified = modified,
                        expires = expires,
                    )
                }
            }
        } catch (e: IOException) {
            MapResourceLoad.Failed(
                reason = MapResourceError.Connection,
                message = e.message ?: "Network error while loading map style",
            )
        }
    }
)

private suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(
        object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) {
                    continuation.resume(response)
                } else {
                    response.close()
                }
            }
        }
    )
}

private fun parseCacheExpiry(response: Response): Instant? {
    val maxAgeSeconds = response.cacheControl.maxAgeSeconds
    if (maxAgeSeconds >= 0) {
        return Clock.System.now() + maxAgeSeconds.seconds
    }
    return response.header("Expires")?.let(::parseHttpDate)
}

private fun parseRetryAfter(response: Response): Instant? {
    val raw = response.header("Retry-After")?.trim() ?: return null
    raw.toLongOrNull()?.let { seconds ->
        return Clock.System.now() + seconds.seconds
    }
    return parseHttpDate(raw)
}

private fun parseHttpDate(value: String): Instant? = runCatching {
    val epochMillis = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
        .toInstant()
        .toEpochMilli()
    Instant.fromEpochMilliseconds(epochMillis)
}.getOrNull()

private fun formatHttpDate(instant: Instant): String =
    DateTimeFormatter.RFC_1123_DATE_TIME.format(
        JavaInstant.ofEpochMilli(instant.toEpochMilliseconds()).atZone(ZoneOffset.UTC)
    )
