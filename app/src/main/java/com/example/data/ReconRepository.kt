package com.example.data

import com.example.model.DorkAddonTemplate
import com.example.model.ReconMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReconRepository(private val dao: ReconDao) {

    val historyFlow: Flow<List<ReconHistoryEntity>> = dao.getAllHistory()

    val customAddonsFlow: Flow<List<DorkAddonTemplate>> = dao.getAllCustomAddons().map { list ->
        list.map { entity ->
            val mode = runCatching { ReconMode.valueOf(entity.modeName) }.getOrDefault(ReconMode.USERNAME)
            DorkAddonTemplate(
                id = "custom_${entity.id}",
                title = entity.title,
                description = entity.description,
                mode = mode,
                categoryTag = entity.categoryTag,
                queryTemplate = entity.queryTemplate,
                defaultEnabled = true,
                isCustom = true
            )
        }
    }

    suspend fun logReconScan(
        targetQuery: String,
        modeName: String,
        engineName: String,
        foundCount: Int,
        dorkCount: Int,
        summarySnippet: String
    ) {
        dao.insertHistory(
            ReconHistoryEntity(
                targetQuery = targetQuery,
                modeName = modeName,
                engineName = engineName,
                foundPlatformCount = foundCount,
                generatedDorkCount = dorkCount,
                summarySnippet = summarySnippet
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = dao.deleteHistoryById(id)

    suspend fun clearHistory() = dao.clearAllHistory()

    suspend fun addCustomDorkAddon(
        title: String,
        description: String,
        mode: ReconMode,
        categoryTag: String,
        queryTemplate: String
    ) {
        dao.insertCustomAddon(
            CustomDorkAddonEntity(
                title = title.trim(),
                description = description.trim().ifEmpty { "Custom investigator Google Dork add-on" },
                modeName = mode.name,
                categoryTag = categoryTag.trim().uppercase().ifEmpty { "CUSTOM" },
                queryTemplate = queryTemplate.trim()
            )
        )
    }

    suspend fun deleteCustomDorkAddon(addonId: String) {
        val numericId = addonId.removePrefix("custom_").toLongOrNull() ?: return
        dao.deleteCustomAddonById(numericId)
    }
}
