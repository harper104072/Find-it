package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ReconHistoryEntity
import com.example.data.ReconRepository
import com.example.engine.DorkEngine
import com.example.engine.LiveReconEngine
import com.example.model.DorkAddonTemplate
import com.example.model.GeneratedDorkUrl
import com.example.model.LiveProbeResult
import com.example.model.ProbeStatus
import com.example.model.ReconMode
import com.example.model.SearchEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WorkbenchTab {
    RECON,
    DORK_LAB,
    SAVED_LOG
}

data class ReconUiState(
    val activeTab: WorkbenchTab = WorkbenchTab.RECON,
    val selectedMode: ReconMode = ReconMode.USERNAME,
    val targetInput: String = "",
    val selectedEngine: SearchEngine = SearchEngine.GOOGLE,
    val enabledAddonIds: Set<String> = DorkEngine.builtInAddons
        .filter { it.defaultEnabled }
        .map { it.id }
        .toSet(),
    val siteRestriction: String = "",
    val excludeTerms: String = "",
    val showAdvancedModifiers: Boolean = false,
    val isScanning: Boolean = false,
    val hasScannedCurrentTarget: Boolean = false,
    val liveProbeResults: List<LiveProbeResult> = emptyList(),
    val usernamePermutations: List<String> = emptyList(),
    val filterOnlyFoundProbes: Boolean = false,
    // Dork Lab interactive builder state
    val labTargetPreview: String = "torvalds",
    val labMode: ReconMode = ReconMode.USERNAME,
    val labTitle: String = "",
    val labCategory: String = "CUSTOM",
    val labDescription: String = "",
    val labQueryTemplate: String = "\"{target}\" (site:github.com OR site:gitlab.com) filetype:yml",
    // Auto-runner queue sheet
    val showAutoQueueSheet: Boolean = false,
    val autoQueueIndex: Int = 0,
    val statusBannerMessage: String? = null
)

class ReconViewModel(
    private val repository: ReconRepository,
    private val liveReconEngine: LiveReconEngine = LiveReconEngine()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReconUiState())
    val uiState: StateFlow<ReconUiState> = _uiState.asStateFlow()

    val historyList: StateFlow<List<ReconHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAddons: StateFlow<List<DorkAddonTemplate>> = repository.customAddonsFlow
        .combine(_uiState) { customList, state ->
            val combined = DorkEngine.builtInAddons + customList
            // Ensure newly added custom addons are automatically enabled
            val customIds = customList.map { it.id }.toSet()
            if (!state.enabledAddonIds.containsAll(customIds) && customIds.isNotEmpty()) {
                _uiState.update { it.copy(enabledAddonIds = it.enabledAddonIds + customIds) }
            }
            combined
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DorkEngine.builtInAddons)

    val generatedDorks: StateFlow<List<GeneratedDorkUrl>> = combine(
        _uiState,
        allAddons
    ) { state, addons ->
        val modeAddons = addons.filter { it.mode == state.selectedMode && it.id in state.enabledAddonIds }
        val effectiveTarget = state.targetInput.ifBlank {
            when (state.selectedMode) {
                ReconMode.USERNAME -> "torvalds"
                ReconMode.EMAIL -> "security@github.com"
                ReconMode.PHONE -> "+1 415 555 0199"
            }
        }
        DorkEngine.buildDorkUrls(
            targetInput = effectiveTarget,
            mode = state.selectedMode,
            enabledAddons = modeAddons,
            engine = state.selectedEngine,
            siteRestriction = state.siteRestriction,
            excludeTerms = state.excludeTerms
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: WorkbenchTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectMode(mode: ReconMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                liveProbeResults = emptyList(),
                usernamePermutations = emptyList(),
                hasScannedCurrentTarget = false
            )
        }
    }

    fun updateTargetInput(input: String) {
        _uiState.update { it.copy(targetInput = input) }
    }

    fun applyQuickSample(sample: String, mode: ReconMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                targetInput = sample,
                activeTab = WorkbenchTab.RECON
            )
        }
        executeReconScan(sample, mode)
    }

    fun pivotToTarget(query: String, mode: ReconMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                targetInput = query,
                activeTab = WorkbenchTab.RECON,
                statusBannerMessage = "Pivoted investigation to ${mode.label}: $query"
            )
        }
        executeReconScan(query, mode)
    }

    fun selectSearchEngine(engine: SearchEngine) {
        _uiState.update { it.copy(selectedEngine = engine) }
    }

    fun toggleDorkAddon(addonId: String) {
        _uiState.update { state ->
            val updated = if (addonId in state.enabledAddonIds) {
                state.enabledAddonIds - addonId
            } else {
                state.enabledAddonIds + addonId
            }
            state.copy(enabledAddonIds = updated)
        }
    }

    fun toggleAllAddonsForCurrentMode(enableAll: Boolean) {
        val modeAddons = allAddons.value.filter { it.mode == _uiState.value.selectedMode }.map { it.id }.toSet()
        _uiState.update { state ->
            val updated = if (enableAll) {
                state.enabledAddonIds + modeAddons
            } else {
                state.enabledAddonIds - modeAddons
            }
            state.copy(enabledAddonIds = updated)
        }
    }

    fun toggleAdvancedModifiers() {
        _uiState.update { it.copy(showAdvancedModifiers = !it.showAdvancedModifiers) }
    }

    fun updateSiteRestriction(site: String) {
        _uiState.update { it.copy(siteRestriction = site) }
    }

    fun updateExcludeTerms(exclude: String) {
        _uiState.update { it.copy(excludeTerms = exclude) }
    }

    fun toggleFilterOnlyFound() {
        _uiState.update { it.copy(filterOnlyFoundProbes = !it.filterOnlyFoundProbes) }
    }

    fun openAutoQueueLauncher() {
        _uiState.update { it.copy(showAutoQueueSheet = true, autoQueueIndex = 0) }
    }

    fun closeAutoQueueLauncher() {
        _uiState.update { it.copy(showAutoQueueSheet = false) }
    }

    fun advanceAutoQueueIndex(delta: Int, maxCount: Int) {
        if (maxCount <= 0) return
        _uiState.update {
            val next = (it.autoQueueIndex + delta).coerceIn(0, maxCount - 1)
            it.copy(autoQueueIndex = next)
        }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun executeReconScan(
        overrideInput: String? = null,
        overrideMode: ReconMode? = null
    ) {
        val currentState = _uiState.value
        val mode = overrideMode ?: currentState.selectedMode
        val rawInput = (overrideInput ?: currentState.targetInput).trim()
        if (rawInput.isEmpty()) {
            _uiState.update { it.copy(statusBannerMessage = "Enter a target ${mode.label.lowercase()} to scan.") }
            return
        }

        val perms = if (mode == ReconMode.USERNAME) {
            DorkEngine.generateUsernamePermutations(rawInput)
        } else {
            emptyList()
        }

        _uiState.update {
            it.copy(
                isScanning = true,
                hasScannedCurrentTarget = true,
                usernamePermutations = perms,
                statusBannerMessage = null
            )
        }

        viewModelScope.launch {
            val results = when (mode) {
                ReconMode.USERNAME -> liveReconEngine.runUsernameProbes(rawInput)
                ReconMode.EMAIL -> liveReconEngine.runEmailProbes(rawInput)
                ReconMode.PHONE -> liveReconEngine.runPhoneProbes(rawInput)
            }
            val sortedResults = results.sortedBy {
                when (it.status) {
                    ProbeStatus.FOUND -> 0
                    ProbeStatus.WARNING -> 1
                    ProbeStatus.INFO -> 2
                    ProbeStatus.NOT_FOUND -> 3
                    ProbeStatus.ERROR -> 4
                    ProbeStatus.CHECKING -> 5
                }
            }
            val foundCount = sortedResults.count { it.status == ProbeStatus.FOUND }
            val currentDorks = generatedDorks.value
            val summary = buildString {
                val topFound = sortedResults.filter { it.status == ProbeStatus.FOUND }.take(4).map { it.platformName }
                if (topFound.isNotEmpty()) {
                    append("Verified on: ${topFound.joinToString(", ")}")
                } else {
                    append("${currentDorks.size} Google Dork URLs armed")
                }
            }

            repository.logReconScan(
                targetQuery = rawInput,
                modeName = mode.name,
                engineName = _uiState.value.selectedEngine.displayName,
                foundCount = foundCount,
                dorkCount = currentDorks.size,
                summarySnippet = summary
            )

            _uiState.update {
                it.copy(
                    isScanning = false,
                    liveProbeResults = sortedResults
                )
            }
        }
    }

    // Dork Lab Methods
    fun updateLabMode(mode: ReconMode) {
        val sampleTarget = when (mode) {
            ReconMode.USERNAME -> "torvalds"
            ReconMode.EMAIL -> "security@github.com"
            ReconMode.PHONE -> "+1 415 555 0199"
        }
        _uiState.update { it.copy(labMode = mode, labTargetPreview = sampleTarget) }
    }

    fun updateLabTargetPreview(preview: String) {
        _uiState.update { it.copy(labTargetPreview = preview) }
    }

    fun updateLabTitle(title: String) {
        _uiState.update { it.copy(labTitle = title) }
    }

    fun updateLabCategory(category: String) {
        _uiState.update { it.copy(labCategory = category) }
    }

    fun updateLabDescription(desc: String) {
        _uiState.update { it.copy(labDescription = desc) }
    }

    fun updateLabQueryTemplate(template: String) {
        _uiState.update { it.copy(labQueryTemplate = template) }
    }

    fun appendOperatorToLabTemplate(operatorToken: String) {
        _uiState.update { state ->
            val sep = if (state.labQueryTemplate.isBlank() || state.labQueryTemplate.endsWith(" ")) "" else " "
            state.copy(labQueryTemplate = "${state.labQueryTemplate}$sep$operatorToken")
        }
    }

    fun saveCustomAddonFromLab() {
        val state = _uiState.value
        if (state.labTitle.isBlank() || state.labQueryTemplate.isBlank()) {
            _uiState.update { it.copy(statusBannerMessage = "Provide both an add-on title and a dork template.") }
            return
        }
        viewModelScope.launch {
            repository.addCustomDorkAddon(
                title = state.labTitle,
                description = state.labDescription,
                mode = state.labMode,
                categoryTag = state.labCategory,
                queryTemplate = state.labQueryTemplate
            )
            _uiState.update {
                it.copy(
                    labTitle = "",
                    labDescription = "",
                    statusBannerMessage = "Saved custom add-on to ${state.labMode.label} Dork Matrix!"
                )
            }
        }
    }

    fun deleteCustomAddon(addonId: String) {
        viewModelScope.launch {
            repository.deleteCustomDorkAddon(addonId)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun buildExportDossierText(): String {
        val state = _uiState.value
        val dorks = generatedDorks.value
        return buildString {
            appendLine("=== RECONPULSE OSINT DOSSIER ===")
            appendLine("Target: ${state.targetInput.ifBlank { "(Sample Preview)" }}")
            appendLine("Mode: ${state.selectedMode.label}")
            appendLine("Search Engine: ${state.selectedEngine.displayName}")
            appendLine()
            if (state.liveProbeResults.isNotEmpty()) {
                appendLine("--- LIVE TELEMETRY & DIRECT PROBES ---")
                state.liveProbeResults.forEach { probe ->
                    appendLine("[${probe.status.name}] ${probe.platformName}: ${probe.summary}")
                    probe.targetUrl?.let { appendLine("   URL: $it") }
                    probe.details.forEach { (k, v) ->
                        appendLine("   • $k: $v")
                    }
                }
                appendLine()
            }
            appendLine("--- GENERATED GOOGLE DORK ADD-ON URLS (${dorks.size}) ---")
            dorks.forEachIndexed { idx, dork ->
                appendLine("${idx + 1}. [${dork.categoryTag}] ${dork.title}")
                appendLine("   Dork: ${dork.rawDorkQuery}")
                appendLine("   URL:  ${dork.encodedSearchUrl}")
            }
        }
    }

    class Factory(private val repository: ReconRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReconViewModel(repository) as T
        }
    }
}
