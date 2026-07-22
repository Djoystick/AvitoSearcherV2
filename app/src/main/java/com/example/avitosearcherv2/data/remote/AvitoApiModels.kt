package com.example.avitosearcherv2.data.remote

import com.google.gson.annotations.SerializedName

// Root response from /web/1/main/items
data class AvitoApiResponse(
    @SerializedName("items") val items: List<AvitoApiItem>? = null,
    @SerializedName("context") val context: String? = null
)

data class AvitoApiItem(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("title") val title: String = "",
    @SerializedName("urlPath") val urlPath: String = "",
    @SerializedName("priceDetailed") val priceDetailed: AvitoPrice? = null,
    @SerializedName("images") val images: List<Map<String, String>>? = null,
    @SerializedName("location") val location: AvitoLocation? = null
) {
    val price: String get() = priceDetailed?.string?.trim()?.ifEmpty { "Цена не указана" } ?: "Цена не указана"
    val imageUrl: String? get() = images?.firstOrNull()?.get("278x278")
    val fullUrl: String get() = "https://www.avito.ru${urlPath.substringBefore("?")}"
    val itemId: String get() = id.toString()
}

data class AvitoPrice(
    @SerializedName("string") val string: String = "",
    @SerializedName("value") val value: Long = 0
)

data class AvitoLocation(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("name") val name: String = ""
)
