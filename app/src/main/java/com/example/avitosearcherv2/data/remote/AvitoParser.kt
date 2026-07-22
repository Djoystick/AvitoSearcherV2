package com.example.avitosearcherv2.data.remote

import android.util.Log
import com.example.avitosearcherv2.data.local.entity.SearchResultEntity
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException

class AvitoParser {

    companion object {
        private const val TAG = "AvitoParser"
        private val gson = Gson()

        // Fallback HTML selectors (for compatibility when API fails)
        private val ITEM_SELECTORS = listOf(
            "[data-marker=item]",
            "[data-marker=catalog-serp-item]",
            "[data-item-id]",
            ".iva-item-root",
            "[class*=item-root]"
        )
    }

    /**
     * PRIMARY: Parse JSON from the internal Avito API endpoint (/web/1/main/items).
     * This is the reliable method — returns clean structured data, not blocked by JS rendering.
     */
    fun parseApiJson(queryId: Int, json: String): List<SearchResultEntity> {
        return try {
            val response = gson.fromJson(json, AvitoApiResponse::class.java)
            val items = response.items ?: return emptyList()

            Log.d(TAG, "API returned ${items.size} items")

            items.mapNotNull { apiItem ->
                try {
                    if (apiItem.id == 0L) return@mapNotNull null
                    SearchResultEntity(
                        queryId = queryId,
                        itemId = apiItem.itemId,
                        title = apiItem.title.ifBlank { "Без названия" },
                        price = apiItem.price,
                        url = apiItem.fullUrl,
                        imageUrl = apiItem.imageUrl
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to map API item ${apiItem.id}: ${e.message}")
                    null
                }
            }
        } catch (e: JsonSyntaxException) {
            Log.e(TAG, "JSON parse error: ${e.message}")
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected parse error: ${e.message}")
            emptyList()
        }
    }

    /**
     * FALLBACK: Parse HTML using Jsoup with multi-level selectors.
     * Used when API endpoint is unavailable.
     */
    fun parseHtmlToResults(queryId: Int, html: String): List<SearchResultEntity> {
        val document = org.jsoup.Jsoup.parse(html)
        val items = mutableListOf<SearchResultEntity>()

        var elements = org.jsoup.select.Elements()
        for (selector in ITEM_SELECTORS) {
            try {
                val found = document.select(selector)
                if (found.isNotEmpty()) {
                    Log.d(TAG, "HTML fallback: found ${found.size} items with '$selector'")
                    elements = found
                    break
                }
            } catch (e: Exception) {
                Log.w(TAG, "Selector '$selector' failed: ${e.message}")
            }
        }

        if (elements.isEmpty()) {
            Log.w(TAG, "HTML fallback: no items found with any selector")
            return emptyList()
        }

        for (element in elements) {
            try {
                val id = element.attr("data-item-id").ifEmpty { element.attr("data-id") }
                if (id.isEmpty()) continue

                val title = element.selectFirst("[itemprop=name]")?.text()
                    ?: element.selectFirst("[data-marker=item-title]")?.text()
                    ?: element.selectFirst("h3")?.text()
                    ?: "Без названия"

                val price = element.selectFirst("[itemprop=price]")?.attr("content")?.ifEmpty {
                    element.selectFirst("[data-marker=item-price]")?.text()
                } ?: element.selectFirst("[class*=price]")?.text() ?: "Цена не указана"

                val href = element.selectFirst("a[itemprop=url]")?.attr("href")
                    ?: element.selectFirst("a[data-marker=item-title]")?.attr("href")
                    ?: ""
                val url = if (href.startsWith("http")) href else "https://www.avito.ru$href"

                items.add(SearchResultEntity(queryId = queryId, itemId = id, title = title, price = price, url = url))
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse HTML item: ${e.message}")
            }
        }

        return items
    }
}
