package com.example.avitosearcherv2.utils

import android.content.Context
import android.net.Uri
import com.example.avitosearcherv2.data.local.dao.SearchDao
import com.example.avitosearcherv2.data.local.entity.SearchQueryEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BackupManager {
    suspend fun exportQueries(context: Context, uri: Uri, queries: List<SearchQueryEntity>) = withContext(Dispatchers.IO) {
        try {
            val json = Gson().toJson(queries)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray())
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun importQueries(context: Context, uri: Uri, searchDao: SearchDao) = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().use { it.readText() }
            }
            if (json != null) {
                val type = object : TypeToken<List<SearchQueryEntity>>() {}.type
                val queries: List<SearchQueryEntity> = Gson().fromJson(json, type)
                
                queries.forEach {
                    searchDao.insertQuery(SearchQueryEntity(title = it.title, queryUrl = it.queryUrl, isActive = false))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }
}
