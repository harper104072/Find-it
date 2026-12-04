package com.example.model

enum class ReconMode(val label: String) {
    USERNAME("Username"),
    EMAIL("Email"),
    PHONE("Phone")
}

enum class SearchEngine(
    val displayName: String,
    val baseUrl: String,
    val queryParam: String
) {
    GOOGLE("Google", "https://www.google.com/search", "q"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/", "q"),
    BING("Bing", "https://www.bing.com/search", "q"),
    BRAVE("Brave", "https://search.brave.com/search", "q"),
    YANDEX("Yandex", "https://yandex.com/search/", "text")
}

enum class ProbeStatus {
    FOUND,
    NOT_FOUND,
    INFO,
    WARNING,
    ERROR,
    CHECKING
}

data class LiveProbeResult(
    val id: String,
    val platformName: String,
    val category: String,
    val status: ProbeStatus,
    val summary: String,
    val details: Map<String, String> = emptyMap(),
    val targetUrl: String? = null,
    val latencyMs: Long = 0L,
    val pivotQuery: String? = null,
    val pivotMode: ReconMode? = null
)

data class DorkAddonTemplate(
    val id: String,
    val title: String,
    val description: String,
    val mode: ReconMode,
    val categoryTag: String,
    val queryTemplate: String,
    val defaultEnabled: Boolean = true,
    val isCustom: Boolean = false
)

data class GeneratedDorkUrl(
    val addonId: String,
    val title: String,
    val categoryTag: String,
    val description: String,
    val rawDorkQuery: String,
    val encodedSearchUrl: String,
    val engine: SearchEngine
)

data class PhoneFormatBreakdown(
    val rawInput: String,
    val e164: String,
    val digitsOnly: String,
    val countryCode: String,
    val detectedRegion: String,
    val nationalDigits: String,
    val dashedFormat: String,
    val parensFormat: String,
    val dottedFormat: String,
    val spacedIntlFormat: String,
    val lineTypeHint: String
)

data class EmailBreakdown(
    val fullEmail: String,
    val localPart: String,
    val baseUserWithoutTag: String,
    val subAddressTag: String?,
    val domain: String,
    val md5Hash: String,
    val isFreeProvider: Boolean,
    val isDisposableSuspect: Boolean
)
