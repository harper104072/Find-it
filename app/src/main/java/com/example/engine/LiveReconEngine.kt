package com.example.engine

import com.example.model.LiveProbeResult
import com.example.model.ProbeStatus
import com.example.model.ReconMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class LiveReconEngine(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    suspend fun runUsernameProbes(rawUsername: String): List<LiveProbeResult> = withContext(Dispatchers.IO) {
        val username = rawUsername.trim().removePrefix("@")
        if (username.isEmpty()) return@withContext emptyList()
        val encoded = URLEncoder.encode(username, "UTF-8")

        coroutineScope {
            val jobs = listOf(
                async { probeGitHub(username, encoded) },
                async { probeReddit(username, encoded) },
                async { probeHackerNews(username, encoded) },
                async { probeGitLab(username, encoded) },
                async { probeKeybase(username, encoded) },
                async { probeMastodon(username, encoded) },
                async { probeDevTo(username, encoded) },
                async { probePyPi(username, encoded) },
                async { probeNpm(username, encoded) },
                async { probeChessCom(username, encoded) },
                async { probeGravatarUsername(username, encoded) },
                async { probeLinktree(username, encoded) }
            )
            jobs.awaitAll()
        }
    }

    suspend fun runEmailProbes(rawEmail: String): List<LiveProbeResult> = withContext(Dispatchers.IO) {
        val breakdown = DorkEngine.parseEmail(rawEmail)
        val results = mutableListOf<LiveProbeResult>()

        // 1. Structural & Handle Pivot Analysis
        val localDetails = mutableMapOf(
            "Local Handle" to breakdown.localPart,
            "Root Username" to breakdown.baseUserWithoutTag,
            "Domain" to breakdown.domain,
            "Gravatar MD5" to breakdown.md5Hash,
            "Provider Type" to when {
                breakdown.isDisposableSuspect -> "Disposable / Temp Mail Suspect"
                breakdown.isFreeProvider -> "Public Consumer Webmail"
                else -> "Custom / Organization Domain"
            }
        )
        breakdown.subAddressTag?.let { localDetails["Sub-Address Tag (+tag)"] = it }

        results.add(
            LiveProbeResult(
                id = "email_structure",
                platformName = "Identity Handle & Syntax Breakdown",
                category = "EXTRACTION",
                status = if (breakdown.isDisposableSuspect) ProbeStatus.WARNING else ProbeStatus.INFO,
                summary = "Extracted username '${breakdown.baseUserWithoutTag}' on '${breakdown.domain}'. Tap Pivot to scan handle across platforms.",
                details = localDetails,
                pivotQuery = breakdown.baseUserWithoutTag,
                pivotMode = ReconMode.USERNAME
            )
        )

        // 2. Concurrent Network Probes (Gravatar, DNS MX, DNS SPF/DMARC, OpenPGP Keyserver, GitHub Email Lookup)
        val networkResults = coroutineScope {
            listOf(
                async { probeGravatarEmail(breakdown.fullEmail, breakdown.md5Hash) },
                async { probeDnsMxRecords(breakdown.domain) },
                async { probeDnsTxtSecurity(breakdown.domain) },
                async { probeOpenPgpKeyserver(breakdown.fullEmail) },
                async { probeGitHubEmailSearch(breakdown.fullEmail, breakdown.baseUserWithoutTag) }
            ).awaitAll()
        }
        results.addAll(networkResults)
        results
    }

    suspend fun runPhoneProbes(rawPhone: String): List<LiveProbeResult> = withContext(Dispatchers.IO) {
        val phone = DorkEngine.parsePhone(rawPhone)
        val noPlus = phone.e164.removePrefix("+")

        listOf(
            LiveProbeResult(
                id = "phone_e164_matrix",
                platformName = "ITU-T E.164 & Regional Telemetry",
                category = "TELECOM",
                status = if (phone.digitsOnly.length in 10..15) ProbeStatus.FOUND else ProbeStatus.WARNING,
                summary = "${phone.detectedRegion} • ${phone.lineTypeHint}",
                details = mapOf(
                    "E.164 Standard" to phone.e164,
                    "Country Prefix" to "+${phone.countryCode} (${phone.detectedRegion})",
                    "National Number" to phone.nationalDigits,
                    "Dashed Format" to phone.dashedFormat,
                    "Parenthesized" to phone.parensFormat,
                    "Dotted Format" to phone.dottedFormat
                )
            ),
            LiveProbeResult(
                id = "phone_whatsapp",
                platformName = "WhatsApp Direct Profile Endpoint",
                category = "MESSAGING",
                status = ProbeStatus.INFO,
                summary = "Direct wa.me endpoint ready for account existence & avatar verification",
                details = mapOf("Endpoint" to "https://wa.me/$noPlus"),
                targetUrl = "https://wa.me/$noPlus"
            ),
            LiveProbeResult(
                id = "phone_telegram",
                platformName = "Telegram Phone Resolver Link",
                category = "MESSAGING",
                status = ProbeStatus.INFO,
                summary = "Direct t.me/+${noPlus} deep resolver link",
                details = mapOf("Endpoint" to "https://t.me/+${noPlus}"),
                targetUrl = "https://t.me/+${noPlus}"
            ),
            LiveProbeResult(
                id = "phone_thatsthem",
                platformName = "Public Directory Reverse Lookup",
                category = "DIRECTORY",
                status = ProbeStatus.INFO,
                summary = "Formatted reverse lookup query for ${phone.dashedFormat}",
                details = mapOf("Format" to phone.dashedFormat),
                targetUrl = "https://www.google.com/search?q=${URLEncoder.encode("\"${phone.dashedFormat}\" OR \"${phone.parensFormat}\" OR \"${phone.e164}\"", "UTF-8")}"
            )
        )
    }

    private fun probeGitHub(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val url = "https://api.github.com/users/$encoded"
        val profileUrl = "https://github.com/$encoded"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "ReconPulse-OSINT-Android/1.0")
                .header("Accept", "application/vnd.github+json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val name = json.optString("name").takeIf { it.isNotBlank() && it != "null" } ?: username
                    val bio = json.optString("bio").takeIf { it.isNotBlank() && it != "null" } ?: "No public bio"
                    val repos = json.optInt("public_repos", 0)
                    val followers = json.optInt("followers", 0)
                    val location = json.optString("location").takeIf { it.isNotBlank() && it != "null" }
                    val blog = json.optString("blog").takeIf { it.isNotBlank() && it != "null" }
                    val created = json.optString("created_at").take(10)
                    val details = mutableMapOf(
                        "Display Name" to name,
                        "Public Repos" to repos.toString(),
                        "Followers" to followers.toString(),
                        "Created" to created
                    )
                    location?.let { details["Location"] = it }
                    blog?.let { details["Website"] = it }
                    LiveProbeResult(
                        id = "gh_$username",
                        platformName = "GitHub",
                        category = "DEV",
                        status = ProbeStatus.FOUND,
                        summary = "$name • $repos repos • $followers followers ($bio)",
                        details = details,
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else if (resp.code == 404) {
                    LiveProbeResult(
                        id = "gh_$username",
                        platformName = "GitHub",
                        category = "DEV",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "No GitHub account registered for @$username",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "gh_$username",
                        platformName = "GitHub",
                        category = "DEV",
                        status = ProbeStatus.INFO,
                        summary = "HTTP ${resp.code} — Tap to verify profile directly",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "gh_$username",
                platformName = "GitHub",
                category = "DEV",
                status = ProbeStatus.ERROR,
                summary = "Probe failed (${e.javaClass.simpleName}) — Tap to open profile URL",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeReddit(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://www.reddit.com/user/$encoded/about.json"
        val profileUrl = "https://www.reddit.com/user/$encoded"
        return try {
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "android:com.aistudio.reconpulse:v1.0 (by /u/reconpulse)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty()
                if (resp.code == 200 && body.contains("\"data\"")) {
                    val data = JSONObject(body).optJSONObject("data")
                    if (data != null && data.has("name")) {
                        val totalKarma = data.optInt("total_karma", data.optInt("link_karma", 0) + data.optInt("comment_karma", 0))
                        LiveProbeResult(
                            id = "rd_$username",
                            platformName = "Reddit",
                            category = "SOCIAL",
                            status = ProbeStatus.FOUND,
                            summary = "u/$username active • $totalKarma total karma",
                            details = mapOf(
                                "Handle" to "u/${data.optString("name", username)}",
                                "Total Karma" to totalKarma.toString(),
                                "Comment Karma" to data.optInt("comment_karma", 0).toString()
                            ),
                            targetUrl = profileUrl,
                            latencyMs = elapsed
                        )
                    } else {
                        LiveProbeResult(
                            id = "rd_$username",
                            platformName = "Reddit",
                            category = "SOCIAL",
                            status = ProbeStatus.NOT_FOUND,
                            summary = "u/$username not found on Reddit",
                            targetUrl = profileUrl,
                            latencyMs = elapsed
                        )
                    }
                } else if (resp.code == 404) {
                    LiveProbeResult(
                        id = "rd_$username",
                        platformName = "Reddit",
                        category = "SOCIAL",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "u/$username not found on Reddit",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "rd_$username",
                        platformName = "Reddit",
                        category = "SOCIAL",
                        status = ProbeStatus.INFO,
                        summary = "HTTP ${resp.code} — Tap to inspect u/$username directly",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "rd_$username",
                platformName = "Reddit",
                category = "SOCIAL",
                status = ProbeStatus.INFO,
                summary = "Tap to inspect Reddit profile u/$username",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeHackerNews(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://hacker-news.firebaseio.com/v0/user/$encoded.json"
        val profileUrl = "https://news.ycombinator.com/user?id=$encoded"
        return try {
            val req = Request.Builder().url(apiUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty().trim()
                if (resp.code == 200 && body.isNotEmpty() && body != "null") {
                    val json = JSONObject(body)
                    val karma = json.optInt("karma", 0)
                    LiveProbeResult(
                        id = "hn_$username",
                        platformName = "Hacker News",
                        category = "TECH",
                        status = ProbeStatus.FOUND,
                        summary = "Verified HN user '$username' • $karma karma",
                        details = mapOf(
                            "User ID" to json.optString("id", username),
                            "Karma" to karma.toString()
                        ),
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "hn_$username",
                        platformName = "Hacker News",
                        category = "TECH",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "No Hacker News profile for '$username'",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "hn_$username",
                platformName = "Hacker News",
                category = "TECH",
                status = ProbeStatus.INFO,
                summary = "Tap to open Hacker News user lookup",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeGitLab(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://gitlab.com/api/v4/users?username=$encoded"
        val profileUrl = "https://gitlab.com/$encoded"
        return try {
            val req = Request.Builder().url(apiUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty().trim()
                if (resp.code == 200 && body.startsWith("[")) {
                    val arr = JSONArray(body)
                    if (arr.length() > 0) {
                        val user = arr.getJSONObject(0)
                        val name = user.optString("name", username)
                        val state = user.optString("state", "active")
                        LiveProbeResult(
                            id = "gl_$username",
                            platformName = "GitLab",
                            category = "DEV",
                            status = ProbeStatus.FOUND,
                            summary = "$name (@$username) • status: $state",
                            details = mapOf(
                                "Display Name" to name,
                                "Account State" to state,
                                "GitLab ID" to user.optInt("id").toString()
                            ),
                            targetUrl = user.optString("web_url", profileUrl),
                            latencyMs = elapsed
                        )
                    } else {
                        LiveProbeResult(
                            id = "gl_$username",
                            platformName = "GitLab",
                            category = "DEV",
                            status = ProbeStatus.NOT_FOUND,
                            summary = "No GitLab account for @$username",
                            targetUrl = profileUrl,
                            latencyMs = elapsed
                        )
                    }
                } else {
                    LiveProbeResult(
                        id = "gl_$username",
                        platformName = "GitLab",
                        category = "DEV",
                        status = ProbeStatus.INFO,
                        summary = "HTTP ${resp.code} — Tap to inspect GitLab profile",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "gl_$username",
                platformName = "GitLab",
                category = "DEV",
                status = ProbeStatus.INFO,
                summary = "Tap to check GitLab profile @$username",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeKeybase(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://keybase.io/_/api/1.0/user/lookup.json?usernames=$encoded"
        val profileUrl = "https://keybase.io/$encoded"
        return try {
            val req = Request.Builder().url(apiUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty()
                if (resp.code == 200) {
                    val json = JSONObject(body)
                    val them = json.optJSONArray("them")
                    val first = if (them != null && them.length() > 0 && !them.isNull(0)) them.optJSONObject(0) else null
                    if (first != null) {
                        val fullName = first.optJSONObject("profile")?.optString("full_name").orEmpty()
                        LiveProbeResult(
                            id = "kb_$username",
                            platformName = "Keybase",
                            category = "CRYPTO",
                            status = ProbeStatus.FOUND,
                            summary = "Keybase cryptographic identity found${if (fullName.isNotBlank()) " ($fullName)" else ""}",
                            details = mapOf("Keybase Profile" to profileUrl),
                            targetUrl = profileUrl,
                            latencyMs = elapsed
                        )
                    } else {
                        LiveProbeResult(
                            id = "kb_$username",
                            platformName = "Keybase",
                            category = "CRYPTO",
                            status = ProbeStatus.NOT_FOUND,
                            summary = "No Keybase identity for '$username'",
                            targetUrl = profileUrl,
                            latencyMs = elapsed
                        )
                    }
                } else {
                    LiveProbeResult(
                        id = "kb_$username",
                        platformName = "Keybase",
                        category = "CRYPTO",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "No Keybase identity for '$username'",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "kb_$username",
                platformName = "Keybase",
                category = "CRYPTO",
                status = ProbeStatus.INFO,
                summary = "Tap to inspect Keybase profile",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeMastodon(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://mastodon.social/api/v1/accounts/lookup?acct=$encoded"
        val profileUrl = "https://mastodon.social/@$encoded"
        return try {
            val req = Request.Builder().url(apiUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val displayName = json.optString("display_name", username)
                    val followers = json.optInt("followers_count", 0)
                    LiveProbeResult(
                        id = "mst_$username",
                        platformName = "Mastodon (mastodon.social)",
                        category = "SOCIAL",
                        status = ProbeStatus.FOUND,
                        summary = "$displayName (@$username@mastodon.social) • $followers followers",
                        details = mapOf(
                            "Display Name" to displayName,
                            "Followers" to followers.toString(),
                            "Statuses" to json.optInt("statuses_count", 0).toString()
                        ),
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "mst_$username",
                        platformName = "Mastodon (mastodon.social)",
                        category = "SOCIAL",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "Not registered on mastodon.social",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "mst_$username",
                platformName = "Mastodon",
                category = "SOCIAL",
                status = ProbeStatus.INFO,
                summary = "Tap to open Mastodon profile",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeDevTo(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://dev.to/api/users/by_username?url=$encoded"
        val profileUrl = "https://dev.to/$encoded"
        return try {
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "ReconPulse-OSINT/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val name = json.optString("name", username)
                    val joined = json.optString("joined_at", "")
                    LiveProbeResult(
                        id = "devto_$username",
                        platformName = "DEV Community (dev.to)",
                        category = "DEV",
                        status = ProbeStatus.FOUND,
                        summary = "$name (@$username) • Joined $joined",
                        details = mapOf(
                            "Name" to name,
                            "Joined" to joined
                        ),
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "devto_$username",
                        platformName = "DEV Community (dev.to)",
                        category = "DEV",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "No dev.to profile for @$username",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "devto_$username",
                platformName = "DEV Community (dev.to)",
                category = "DEV",
                status = ProbeStatus.INFO,
                summary = "Tap to check dev.to profile",
                targetUrl = profileUrl
            )
        }
    }

    private fun probePyPi(username: String, encoded: String): LiveProbeResult {
        return probeHttpStatus(
            id = "pypi_$username",
            platformName = "PyPI Package Index",
            category = "DEV",
            url = "https://pypi.org/user/$encoded/",
            foundSummary = "Active Python Package Index (PyPI) user profile found"
        )
    }

    private fun probeNpm(username: String, encoded: String): LiveProbeResult {
        return probeHttpStatus(
            id = "npm_$username",
            platformName = "NPM Registry",
            category = "DEV",
            url = "https://www.npmjs.com/~$encoded",
            foundSummary = "Active NPM package maintainer profile found"
        )
    }

    private fun probeChessCom(username: String, encoded: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val apiUrl = "https://api.chess.com/pub/player/$encoded"
        val profileUrl = "https://www.chess.com/member/$encoded"
        return try {
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "ReconPulse-OSINT/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val followers = json.optInt("followers", 0)
                    LiveProbeResult(
                        id = "chess_$username",
                        platformName = "Chess.com",
                        category = "GAMING",
                        status = ProbeStatus.FOUND,
                        summary = "Member @$username found • $followers followers",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "chess_$username",
                        platformName = "Chess.com",
                        category = "GAMING",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "Not found on Chess.com",
                        targetUrl = profileUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "chess_$username",
                platformName = "Chess.com",
                category = "GAMING",
                status = ProbeStatus.INFO,
                summary = "Tap to open Chess.com profile",
                targetUrl = profileUrl
            )
        }
    }

    private fun probeGravatarUsername(username: String, encoded: String): LiveProbeResult {
        return probeHttpStatus(
            id = "grav_u_$username",
            platformName = "Gravatar Public Profile",
            category = "IDENTITY",
            url = "https://en.gravatar.com/$encoded.json",
            displayUrl = "https://gravatar.com/$encoded",
            foundSummary = "Public Gravatar identity card exists for '$username'"
        )
    }

    private fun probeLinktree(username: String, encoded: String): LiveProbeResult {
        return probeHttpStatus(
            id = "linktr_$username",
            platformName = "Linktree Bio Hub",
            category = "SOCIAL",
            url = "https://linktr.ee/$encoded",
            foundSummary = "Active Linktree hub found at linktr.ee/$username"
        )
    }

    private fun probeHttpStatus(
        id: String,
        platformName: String,
        category: String,
        url: String,
        displayUrl: String = url,
        foundSummary: String
    ): LiveProbeResult {
        val start = System.currentTimeMillis()
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) ReconPulse/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                when (resp.code) {
                    200 -> LiveProbeResult(
                        id = id,
                        platformName = platformName,
                        category = category,
                        status = ProbeStatus.FOUND,
                        summary = foundSummary,
                        targetUrl = displayUrl,
                        latencyMs = elapsed
                    )
                    404 -> LiveProbeResult(
                        id = id,
                        platformName = platformName,
                        category = category,
                        status = ProbeStatus.NOT_FOUND,
                        summary = "HTTP 404 — Profile not registered",
                        targetUrl = displayUrl,
                        latencyMs = elapsed
                    )
                    else -> LiveProbeResult(
                        id = id,
                        platformName = platformName,
                        category = category,
                        status = ProbeStatus.INFO,
                        summary = "HTTP ${resp.code} — Tap to verify in browser",
                        targetUrl = displayUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = id,
                platformName = platformName,
                category = category,
                status = ProbeStatus.INFO,
                summary = "Tap to check $platformName directly",
                targetUrl = displayUrl
            )
        }
    }

    private fun probeGravatarEmail(email: String, md5: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val avatarUrl = "https://www.gravatar.com/avatar/$md5?d=404"
        val jsonUrl = "https://en.gravatar.com/$md5.json"
        return try {
            val req = Request.Builder()
                .url(avatarUrl)
                .header("User-Agent", "ReconPulse-OSINT/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    var profileSummary = "Active Gravatar avatar confirmed (MD5: ${md5.take(10)}...)"
                    var preferredUsername: String? = null
                    val details = mutableMapOf(
                        "Avatar Endpoint" to avatarUrl,
                        "MD5 Hash" to md5
                    )
                    try {
                        val jsonReq = Request.Builder().url(jsonUrl).build()
                        httpClient.newCall(jsonReq).execute().use { jResp ->
                            if (jResp.code == 200) {
                                val root = JSONObject(jResp.body?.string().orEmpty())
                                val entry = root.optJSONArray("entry")?.optJSONObject(0)
                                if (entry != null) {
                                    val dispName = entry.optString("displayName")
                                    val prefUser = entry.optString("preferredUsername")
                                    if (dispName.isNotBlank()) details["Display Name"] = dispName
                                    if (prefUser.isNotBlank()) {
                                        details["Preferred Handle"] = prefUser
                                        preferredUsername = prefUser
                                    }
                                    profileSummary = "Verified Gravatar Identity: $dispName (@$prefUser)"
                                }
                            }
                        }
                    } catch (_: Exception) {
                    }
                    LiveProbeResult(
                        id = "grav_email_$md5",
                        platformName = "Gravatar Global Avatar & Identity",
                        category = "IDENTITY",
                        status = ProbeStatus.FOUND,
                        summary = profileSummary,
                        details = details,
                        targetUrl = avatarUrl,
                        latencyMs = elapsed,
                        pivotQuery = preferredUsername,
                        pivotMode = if (preferredUsername != null) ReconMode.USERNAME else null
                    )
                } else {
                    LiveProbeResult(
                        id = "grav_email_$md5",
                        platformName = "Gravatar Global Avatar & Identity",
                        category = "IDENTITY",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "No public Gravatar associated with MD5 $md5",
                        details = mapOf("MD5 Hash" to md5),
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "grav_email_$md5",
                platformName = "Gravatar Global Avatar & Identity",
                category = "IDENTITY",
                status = ProbeStatus.INFO,
                summary = "MD5 calculated: $md5 (Tap to check Gravatar)",
                targetUrl = avatarUrl
            )
        }
    }

    private fun probeDnsMxRecords(domain: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val dohUrl = "https://dns.google/resolve?name=${URLEncoder.encode(domain, "UTF-8")}&type=MX"
        return try {
            val req = Request.Builder().url(dohUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val answers = json.optJSONArray("Answer")
                    if (answers != null && answers.length() > 0) {
                        val mxRecords = mutableListOf<String>()
                        for (i in 0 until answers.length()) {
                            val data = answers.getJSONObject(i).optString("data")
                            if (data.isNotBlank()) mxRecords.add(data)
                        }
                        val joined = mxRecords.joinToString(" | ")
                        val providerGuess = when {
                            joined.contains("google", ignoreCase = true) || joined.contains("aspmx", ignoreCase = true) -> "Google Workspace"
                            joined.contains("outlook", ignoreCase = true) || joined.contains("protection.outlook", ignoreCase = true) -> "Microsoft 365 / Exchange"
                            joined.contains("protonmail", ignoreCase = true) -> "ProtonMail"
                            joined.contains("pphosted", ignoreCase = true) -> "Proofpoint Gateway"
                            joined.contains("mimecast", ignoreCase = true) -> "Mimecast Gateway"
                            joined.contains("cloudflare", ignoreCase = true) -> "Cloudflare Email Routing"
                            joined.contains("zoho", ignoreCase = true) -> "Zoho Mail"
                            else -> "Active Mail Exchange"
                        }
                        LiveProbeResult(
                            id = "dns_mx_$domain",
                            platformName = "DNS-over-HTTPS Mail Exchange (MX)",
                            category = "DNS",
                            status = ProbeStatus.FOUND,
                            summary = "$providerGuess • ${mxRecords.size} MX record(s) verified on $domain",
                            details = mapOf(
                                "Detected Provider" to providerGuess,
                                "Primary MX" to mxRecords.firstOrNull().orEmpty(),
                                "All MX Records" to mxRecords.take(3).joinToString(", ")
                            ),
                            targetUrl = "https://dns.google/query?name=$domain&rr_type=MX",
                            latencyMs = elapsed
                        )
                    } else {
                        LiveProbeResult(
                            id = "dns_mx_$domain",
                            platformName = "DNS-over-HTTPS Mail Exchange (MX)",
                            category = "DNS",
                            status = ProbeStatus.WARNING,
                            summary = "No MX records found for domain '$domain' — domain cannot receive standard email",
                            targetUrl = "https://dns.google/query?name=$domain&rr_type=MX",
                            latencyMs = elapsed
                        )
                    }
                } else {
                    LiveProbeResult(
                        id = "dns_mx_$domain",
                        platformName = "DNS-over-HTTPS Mail Exchange (MX)",
                        category = "DNS",
                        status = ProbeStatus.INFO,
                        summary = "Tap to inspect DNS MX records on dns.google",
                        targetUrl = "https://dns.google/query?name=$domain&rr_type=MX",
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "dns_mx_$domain",
                platformName = "DNS-over-HTTPS Mail Exchange (MX)",
                category = "DNS",
                status = ProbeStatus.INFO,
                summary = "Tap to inspect DNS MX records for $domain",
                targetUrl = "https://dns.google/query?name=$domain&rr_type=MX"
            )
        }
    }

    private fun probeDnsTxtSecurity(domain: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val dohUrl = "https://dns.google/resolve?name=${URLEncoder.encode(domain, "UTF-8")}&type=TXT"
        return try {
            val req = Request.Builder().url(dohUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val answers = json.optJSONArray("Answer")
                    val txtList = mutableListOf<String>()
                    if (answers != null) {
                        for (i in 0 until answers.length()) {
                            val d = answers.getJSONObject(i).optString("data").trim('"')
                            if (d.isNotBlank()) txtList.add(d)
                        }
                    }
                    val spf = txtList.firstOrNull { it.startsWith("v=spf1", ignoreCase = true) }
                    val verifications = txtList.filter {
                        it.contains("-site-verification", ignoreCase = true) ||
                            it.contains("MS=", ignoreCase = true) ||
                            it.contains("atlassian", ignoreCase = true) ||
                            it.contains("docusign", ignoreCase = true)
                    }
                    val details = mutableMapOf<String, String>()
                    details["SPF Policy"] = spf ?: "No SPF record published"
                    if (verifications.isNotEmpty()) {
                        details["Domain Verification Tokens"] = verifications.take(3).joinToString(" | ")
                    }
                    details["Total TXT Records"] = txtList.size.toString()

                    LiveProbeResult(
                        id = "dns_txt_$domain",
                        platformName = "Domain SPF & TXT SaaS Footprint",
                        category = "DNS",
                        status = if (spf != null) ProbeStatus.FOUND else ProbeStatus.INFO,
                        summary = if (spf != null) {
                            "SPF active (${spf.take(48)}${if (spf.length > 48) "..." else ""}) • ${txtList.size} TXT records"
                        } else {
                            "${txtList.size} TXT records inspected on $domain"
                        },
                        details = details,
                        targetUrl = "https://dns.google/query?name=$domain&rr_type=TXT",
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "dns_txt_$domain",
                        platformName = "Domain SPF & TXT SaaS Footprint",
                        category = "DNS",
                        status = ProbeStatus.INFO,
                        summary = "Tap to view TXT records for $domain",
                        targetUrl = "https://dns.google/query?name=$domain&rr_type=TXT",
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "dns_txt_$domain",
                platformName = "Domain SPF & TXT SaaS Footprint",
                category = "DNS",
                status = ProbeStatus.INFO,
                summary = "Tap to inspect DNS TXT records for $domain",
                targetUrl = "https://dns.google/query?name=$domain&rr_type=TXT"
            )
        }
    }

    private fun probeOpenPgpKeyserver(email: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val encoded = URLEncoder.encode(email, "UTF-8")
        val apiUrl = "https://keys.openpgp.org/vks/v1/by-email/$encoded"
        val webUrl = "https://keys.openpgp.org/search?q=$encoded"
        return try {
            val req = Request.Builder().url(apiUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    LiveProbeResult(
                        id = "pgp_$email",
                        platformName = "OpenPGP Public Keyserver",
                        category = "CRYPTO",
                        status = ProbeStatus.FOUND,
                        summary = "Verified PGP Public Key published on keys.openpgp.org",
                        details = mapOf("Keyserver Endpoint" to webUrl),
                        targetUrl = webUrl,
                        latencyMs = elapsed
                    )
                } else {
                    LiveProbeResult(
                        id = "pgp_$email",
                        platformName = "OpenPGP Public Keyserver",
                        category = "CRYPTO",
                        status = ProbeStatus.NOT_FOUND,
                        summary = "No PGP public key registered for $email",
                        targetUrl = webUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "pgp_$email",
                platformName = "OpenPGP Public Keyserver",
                category = "CRYPTO",
                status = ProbeStatus.INFO,
                summary = "Tap to search OpenPGP keyserver",
                targetUrl = webUrl
            )
        }
    }

    private fun probeGitHubEmailSearch(email: String, baseUser: String): LiveProbeResult {
        val start = System.currentTimeMillis()
        val encoded = URLEncoder.encode("$email in:email", "UTF-8")
        val apiUrl = "https://api.github.com/search/users?q=$encoded"
        val webUrl = "https://github.com/search?q=${URLEncoder.encode("\"$email\"", "UTF-8")}&type=commits"
        return try {
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "ReconPulse-OSINT/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.code == 200) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val total = json.optInt("total_count", 0)
                    val items = json.optJSONArray("items")
                    if (total > 0 && items != null && items.length() > 0) {
                        val login = items.getJSONObject(0).optString("login", baseUser)
                        LiveProbeResult(
                            id = "gh_email_$email",
                            platformName = "GitHub Public Email Lookup",
                            category = "DEV",
                            status = ProbeStatus.FOUND,
                            summary = "Linked to GitHub account @$login",
                            details = mapOf("GitHub Login" to "@$login"),
                            targetUrl = "https://github.com/$login",
                            latencyMs = elapsed,
                            pivotQuery = login,
                            pivotMode = ReconMode.USERNAME
                        )
                    } else {
                        LiveProbeResult(
                            id = "gh_email_$email",
                            platformName = "GitHub Commit & Account Search",
                            category = "DEV",
                            status = ProbeStatus.INFO,
                            summary = "Not listed on public bio — Tap to search GitHub commit history",
                            targetUrl = webUrl,
                            latencyMs = elapsed
                        )
                    }
                } else {
                    LiveProbeResult(
                        id = "gh_email_$email",
                        platformName = "GitHub Commit & Account Search",
                        category = "DEV",
                        status = ProbeStatus.INFO,
                        summary = "Tap to search GitHub commits for $email",
                        targetUrl = webUrl,
                        latencyMs = elapsed
                    )
                }
            }
        } catch (e: Exception) {
            LiveProbeResult(
                id = "gh_email_$email",
                platformName = "GitHub Commit & Account Search",
                category = "DEV",
                status = ProbeStatus.INFO,
                summary = "Tap to search GitHub commits for $email",
                targetUrl = webUrl
            )
        }
    }
}
