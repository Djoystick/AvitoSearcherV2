package com.example.avitosearcherv2.data.remote

import android.util.Log
import android.net.Uri

/**
 * Converts a regular Avito search URL (that the user saved via the browser)
 * into parameters for the internal Avito API endpoint /web/1/main/items.
 *
 * Example URL: https://www.avito.ru/moskva/telefony_i_aksessuary?q=iphone+13&pmin=5000
 * → locationId, query, params map
 */
object AvitoUrlConverter {

    private const val TAG = "AvitoUrlConverter"

    // Common Avito location slugs → locationId mapping (most popular Russian cities)
    private val LOCATION_MAP = mapOf(
        "rossiya" to 621540L, "all" to 621540L,
        "moskva" to 637640L, "moscow" to 637640L,
        "sankt-peterburg" to 637639L, "spb" to 637639L,
        "novosibirsk" to 637694L,
        "ekaterinburg" to 637686L,
        "kazan" to 637685L,
        "nizhniy_novgorod" to 637693L,
        "chelyabinsk" to 637680L,
        "samara" to 637684L,
        "omsk" to 637696L,
        "rostov-na-donu" to 637691L,
        "ufa" to 637681L,
        "krasnoyarsk" to 637695L,
        "perm" to 637696L,
        "voronezh" to 637688L,
        "volgograd" to 637687L,
        "krasnodar" to 637692L,
        "tyumen" to 637697L
    )

    // Category slugs → categoryId mapping
    private val CATEGORY_MAP = mapOf(
        "telefony_i_aksessuary" to 15L, "telefony" to 84L,
        "elektronika" to 6L,
        "noutbuki" to 25L,
        "planshety" to 26L,
        "televizory" to 23L,
        "kompyutery" to 7L,
        "igry_pristavki_i_programmy" to 29L,
        "foto_i_videokamery" to 21L,
        "avto" to 9L, "avtomobili" to 9L,
        "nedvizhimost" to 4L, "kvartiry" to 16L,
        "mebel_i_interer" to 12L,
        "odezhda_obuv_aksessuary" to 13L,
        "detskiy_mir" to 10L,
        "sport_i_otdykh" to 11L,
        "rabota" to 3L,
        "uslugi" to 8L,
        "zhivotnye" to 5L,
        "hobbi_i_otdykh" to 11L
    )

    data class ApiParams(
        val locationId: Long = 621540L,
        val categoryId: Long? = null,
        val query: String? = null,
        val extraParams: Map<String, String> = emptyMap()
    )

    /**
     * Parse a standard Avito search URL into API parameters.
     */
    fun parse(url: String): ApiParams {
        return try {
            val uri = Uri.parse(url)
            val pathSegments = uri.pathSegments // e.g. ["moskva", "telefony", "..."]

            // Extract location (first path segment)
            val locationSlug = pathSegments.getOrNull(0) ?: "rossiya"
            val locationId = LOCATION_MAP[locationSlug] ?: 621540L

            // Extract category (second path segment, if present)
            val categorySlug = pathSegments.getOrNull(1)
            val categoryId = if (categorySlug != null) CATEGORY_MAP[categorySlug] else null

            // Extract query params
            val query = uri.getQueryParameter("q")
                ?: uri.getQueryParameter("query")

            // Collect extra filter params (pmin, pmax, etc.)
            val extraParams = mutableMapOf<String, String>()
            for (key in listOf("pmin", "pmax", "s", "f", "radius")) {
                uri.getQueryParameter(key)?.let { extraParams[key] = it }
            }

            Log.d(TAG, "Parsed URL: location=$locationSlug($locationId), category=$categorySlug($categoryId), q=$query")

            ApiParams(
                locationId = locationId,
                categoryId = categoryId,
                query = query,
                extraParams = extraParams
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse URL: $url", e)
            ApiParams()
        }
    }

    /**
     * Build the API URL from parsed params.
     */
    fun buildApiUrl(params: ApiParams, page: Int = 1): String {
        val sb = StringBuilder("https://www.avito.ru/web/1/main/items?")
        sb.append("locationId=${params.locationId}")
        sb.append("&lastStamp=0")
        sb.append("&display=list")
        sb.append("&page=$page")

        params.categoryId?.let { sb.append("&categoryId=$it") }
        params.query?.let { sb.append("&query=${Uri.encode(it)}") }

        for ((k, v) in params.extraParams) {
            sb.append("&$k=${Uri.encode(v)}")
        }

        return sb.toString()
    }
}
