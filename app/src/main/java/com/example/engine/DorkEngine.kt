package com.example.engine

import android.net.Uri
import com.example.model.DorkAddonTemplate
import com.example.model.EmailBreakdown
import com.example.model.GeneratedDorkUrl
import com.example.model.PhoneFormatBreakdown
import com.example.model.ReconMode
import com.example.model.SearchEngine
import java.security.MessageDigest

object DorkEngine {

    val builtInAddons: List<DorkAddonTemplate> = listOf(
        // USERNAME ADD-ONS
        DorkAddonTemplate(
            id = "usr_social_sweep",
            title = "Social Graph Sweep",
            description = "Finds exact handle across LinkedIn, X/Twitter, Instagram, TikTok, and Threads.",
            mode = ReconMode.USERNAME,
            categoryTag = "SOCIAL",
            queryTemplate = "(site:linkedin.com/in OR site:x.com OR site:twitter.com OR site:instagram.com OR site:tiktok.com OR site:threads.net) \"{target}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "usr_code_repos",
            title = "Code & Commit Footprints",
            description = "Searches GitHub, GitLab, Bitbucket, and SourceForge for commits, issues, and PRs.",
            mode = ReconMode.USERNAME,
            categoryTag = "DEV",
            queryTemplate = "(site:github.com OR site:gitlab.com OR site:bitbucket.org OR site:sourceforge.net) \"{target}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "usr_paste_sites",
            title = "Paste & Snippet Archives",
            description = "Scans Pastebin, GitHub Gist, Rentry, and Ghostbin for handle mentions.",
            mode = ReconMode.USERNAME,
            categoryTag = "LEAKS",
            queryTemplate = "(site:pastebin.com OR site:gist.github.com OR site:rentry.co OR site:dpaste.org) \"{target}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "usr_url_title",
            title = "Profile URL & Title Directives",
            description = "Matches pages where the handle appears directly inside the URL path or HTML title.",
            mode = ReconMode.USERNAME,
            categoryTag = "DIRECT",
            queryTemplate = "inurl:\"{target}\" OR intitle:\"{target}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "usr_documents",
            title = "Public Documents & Metadata",
            description = "Locates PDF, Word, Excel, and presentation files referencing the username.",
            mode = ReconMode.USERNAME,
            categoryTag = "DOCS",
            queryTemplate = "\"{target}\" (filetype:pdf OR filetype:docx OR filetype:xlsx OR filetype:pptx)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "usr_configs_logs",
            title = "Config, Env & Log Artifacts",
            description = "Detects exposed .env, .json, .yml, .ini, or .log files mentioning the target handle.",
            mode = ReconMode.USERNAME,
            categoryTag = "FILES",
            queryTemplate = "\"{target}\" (filetype:env OR filetype:yml OR filetype:json OR filetype:ini OR filetype:log)",
            defaultEnabled = false
        ),
        DorkAddonTemplate(
            id = "usr_forums_community",
            title = "Forums & Technical Discussions",
            description = "Searches Reddit, Hacker News, StackOverflow, and Medium discussions.",
            mode = ReconMode.USERNAME,
            categoryTag = "FORUMS",
            queryTemplate = "(site:reddit.com OR site:news.ycombinator.com OR site:stackoverflow.com OR site:medium.com) \"{target}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "usr_pgp_keys",
            title = "PGP Keyservers & Identity Proofs",
            description = "Searches OpenPGP keyservers, Keybase, and public cryptographic signatures.",
            mode = ReconMode.USERNAME,
            categoryTag = "CRYPTO",
            queryTemplate = "(site:keys.openpgp.org OR site:keybase.io OR \"BEGIN PGP PUBLIC KEY BLOCK\") \"{target}\"",
            defaultEnabled = false
        ),
        DorkAddonTemplate(
            id = "usr_cloud_storage",
            title = "Cloud Storage & Buckets",
            description = "Checks AWS S3, Azure Blob, Google Cloud Storage, and Firebase URLs for handle.",
            mode = ReconMode.USERNAME,
            categoryTag = "CLOUD",
            queryTemplate = "(site:s3.amazonaws.com OR site:blob.core.windows.net OR site:storage.googleapis.com OR site:firebaseio.com) \"{target}\"",
            defaultEnabled = false
        ),
        DorkAddonTemplate(
            id = "usr_wayback",
            title = "Historical Archive & Cache",
            description = "Searches Internet Archive Wayback Machine and archived web snapshots.",
            mode = ReconMode.USERNAME,
            categoryTag = "ARCHIVE",
            queryTemplate = "(site:web.archive.org OR site:archive.is) \"{target}\"",
            defaultEnabled = false
        ),

        // EMAIL ADD-ONS
        DorkAddonTemplate(
            id = "eml_exact_external",
            title = "External Web Mentions",
            description = "Finds exact email address across the web while excluding its own primary domain.",
            mode = ReconMode.EMAIL,
            categoryTag = "CORE",
            queryTemplate = "\"{target}\" -site:{domain}",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "eml_paste_dumps",
            title = "Paste Sites & Text Dumps",
            description = "Scans Pastebin, Gist, Rentry, and raw text/CSV/SQL files for email appearances.",
            mode = ReconMode.EMAIL,
            categoryTag = "LEAKS",
            queryTemplate = "\"{target}\" (site:pastebin.com OR site:gist.github.com OR site:rentry.co OR filetype:txt OR filetype:csv OR filetype:sql)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "eml_doc_resumes",
            title = "CVs, Spreadsheets & PDFs",
            description = "Discovers published PDFs, resumes, rosters, and spreadsheets containing the email.",
            mode = ReconMode.EMAIL,
            categoryTag = "DOCS",
            queryTemplate = "\"{target}\" (filetype:pdf OR filetype:doc OR filetype:docx OR filetype:xls OR filetype:xlsx)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "eml_git_commits",
            title = "Git Commit Author & Issue Logs",
            description = "Searches GitHub, GitLab, and mailing list patches where email appears as commit author.",
            mode = ReconMode.EMAIL,
            categoryTag = "DEV",
            queryTemplate = "(site:github.com OR site:gitlab.com OR site:lore.kernel.org) \"{target}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "eml_mailing_lists",
            title = "Mailing Lists & Bug Trackers",
            description = "Finds posts in Google Groups, Apache/Debian archives, and public Bugzilla trackers.",
            mode = ReconMode.EMAIL,
            categoryTag = "ARCHIVES",
            queryTemplate = "\"{target}\" (site:groups.google.com OR site:lists.apache.org OR site:lists.debian.org OR inurl:bugzilla)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "eml_whois_dns",
            title = "Historical WHOIS & Domain Records",
            description = "Searches domain registration databases and registrant contact pages tied to the email.",
            mode = ReconMode.EMAIL,
            categoryTag = "WHOIS",
            queryTemplate = "\"{target}\" (\"Registrant Email\" OR \"Admin Email\" OR \"Tech Email\" OR site:who.is OR site:viewdns.info)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "eml_domain_siblings",
            title = "Same-Domain Organizational Roster",
            description = "Discovers sibling email addresses and naming conventions on the same domain.",
            mode = ReconMode.EMAIL,
            categoryTag = "DOMAIN",
            queryTemplate = "\"@{domain}\" -\"{target}\" (filetype:pdf OR filetype:xlsx OR site:linkedin.com OR site:{domain})",
            defaultEnabled = false
        ),
        DorkAddonTemplate(
            id = "eml_social_bios",
            title = "Social Profile Contact Bios",
            description = "Finds social media bios or about sections listing this email address as a contact.",
            mode = ReconMode.EMAIL,
            categoryTag = "SOCIAL",
            queryTemplate = "(site:linkedin.com OR site:x.com OR site:facebook.com OR site:instagram.com) \"{target}\"",
            defaultEnabled = true
        ),

        // PHONE ADD-ONS
        DorkAddonTemplate(
            id = "phn_multi_format_or",
            title = "Multi-Format Master OR Sweep",
            description = "Automatically queries E.164, dashed, parenthesized, and dotted phone variations at once.",
            mode = ReconMode.PHONE,
            categoryTag = "CORE",
            queryTemplate = "\"{phone_e164}\" OR \"{phone_dashed}\" OR \"{phone_parens}\" OR \"{phone_dotted}\" OR \"{phone_spaced}\"",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "phn_social_directories",
            title = "Social Profiles & Professional Bios",
            description = "Searches LinkedIn, Facebook, X, Instagram, and VK for any format of the phone number.",
            mode = ReconMode.PHONE,
            categoryTag = "SOCIAL",
            queryTemplate = "(\"{phone_e164}\" OR \"{phone_dashed}\" OR \"{phone_parens}\" OR \"{phone_national}\") (site:linkedin.com OR site:facebook.com OR site:instagram.com OR site:x.com OR site:vk.com)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "phn_classifieds_ads",
            title = "Classifieds, Listings & Marketplaces",
            description = "Finds historical Craigslist, eBay, Gumtree, and property/vehicle classified ads.",
            mode = ReconMode.PHONE,
            categoryTag = "LISTINGS",
            queryTemplate = "(\"{phone_dashed}\" OR \"{phone_parens}\" OR \"{phone_national}\" OR \"{phone_e164}\") (site:craigslist.org OR site:ebay.com OR site:gumtree.com OR \"call\" OR \"contact\")",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "phn_business_registries",
            title = "Business Registries & Corporate Filings",
            description = "Checks OpenCorporates, Yelp, BBB, SEC filings, and chamber directories.",
            mode = ReconMode.PHONE,
            categoryTag = "CORP",
            queryTemplate = "(\"{phone_dashed}\" OR \"{phone_parens}\" OR \"{phone_e164}\") (site:opencorporates.com OR site:yelp.com OR site:bbb.org OR site:sec.gov)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "phn_documents_vcf",
            title = "Contact Cards, Resumes & Invoices",
            description = "Searches PDFs, Word docs, Excel sheets, and vCard (.vcf) files for the phone number.",
            mode = ReconMode.PHONE,
            categoryTag = "DOCS",
            queryTemplate = "(\"{phone_dashed}\" OR \"{phone_parens}\" OR \"{phone_e164}\") (filetype:pdf OR filetype:docx OR filetype:xlsx OR filetype:vcf)",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "phn_caller_reputation",
            title = "Caller ID & Reverse Lookup Forums",
            description = "Scans caller reputation databases and reverse lookup report boards.",
            mode = ReconMode.PHONE,
            categoryTag = "LOOKUP",
            queryTemplate = "(\"{phone_dashed}\" OR \"{phone_national}\") (site:800notes.com OR site:whocallsme.com OR site:shouldianswer.com OR \"caller\" OR \"phone\")",
            defaultEnabled = true
        ),
        DorkAddonTemplate(
            id = "phn_paste_leaks",
            title = "Paste Dumps & Contact Lists",
            description = "Searches Pastebin, GitHub Gists, and exposed CSV/TXT logs for the phone number.",
            mode = ReconMode.PHONE,
            categoryTag = "LEAKS",
            queryTemplate = "(\"{phone_e164}\" OR \"{phone_digits}\" OR \"{phone_dashed}\") (site:pastebin.com OR site:gist.github.com OR filetype:csv OR filetype:txt)",
            defaultEnabled = false
        )
    )

    private val freeEmailDomains = setOf(
        "gmail.com", "googlemail.com", "yahoo.com", "outlook.com", "hotmail.com",
        "live.com", "icloud.com", "me.com", "aol.com", "proton.me", "protonmail.com",
        "zoho.com", "gmx.com", "mail.com", "yandex.com", "tutanota.com", "fastmail.com"
    )

    private val disposableEmailDomains = setOf(
        "mailinator.com", "guerrillamail.com", "10minutemail.com", "tempmail.com",
        "yopmail.com", "trashmail.com", "sharklasers.com", "getnada.com", "maildrop.cc",
        "dispostable.com", "temp-mail.org", "throwawaymail.com"
    )

    private val countryDialPrefixes = listOf(
        "1" to "US / Canada (NANP)",
        "44" to "United Kingdom",
        "49" to "Germany",
        "33" to "France",
        "34" to "Spain",
        "39" to "Italy",
        "31" to "Netherlands",
        "41" to "Switzerland",
        "43" to "Austria",
        "46" to "Sweden",
        "47" to "Norway",
        "48" to "Poland",
        "61" to "Australia",
        "64" to "New Zealand",
        "81" to "Japan",
        "82" to "South Korea",
        "86" to "China",
        "91" to "India",
        "55" to "Brazil",
        "52" to "Mexico",
        "54" to "Argentina",
        "27" to "South Africa",
        "971" to "United Arab Emirates",
        "972" to "Israel",
        "65" to "Singapore",
        "60" to "Malaysia",
        "62" to "Indonesia",
        "63" to "Philippines",
        "353" to "Ireland",
        "351" to "Portugal",
        "358" to "Finland",
        "32" to "Belgium",
        "45" to "Denmark"
    ).sortedByDescending { it.first.length }

    fun parseEmail(raw: String): EmailBreakdown {
        val clean = raw.trim().lowercase()
        val atIndex = clean.indexOf('@')
        val local = if (atIndex > 0) clean.substring(0, atIndex) else clean
        val domain = if (atIndex > 0 && atIndex < clean.length - 1) clean.substring(atIndex + 1) else "example.com"
        val plusIndex = local.indexOf('+')
        val baseUser = if (plusIndex > 0) local.substring(0, plusIndex) else local
        val tag = if (plusIndex > 0 && plusIndex < local.length - 1) local.substring(plusIndex + 1) else null

        val md5 = md5Hex(clean)
        return EmailBreakdown(
            fullEmail = clean,
            localPart = local,
            baseUserWithoutTag = baseUser,
            subAddressTag = tag,
            domain = domain,
            md5Hash = md5,
            isFreeProvider = domain in freeEmailDomains,
            isDisposableSuspect = domain in disposableEmailDomains
        )
    }

    fun parsePhone(raw: String): PhoneFormatBreakdown {
        val trimmed = raw.trim()
        val hasLeadingPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return PhoneFormatBreakdown(
                rawInput = raw,
                e164 = "+10000000000",
                digitsOnly = "0000000000",
                countryCode = "1",
                detectedRegion = "Unknown",
                nationalDigits = "0000000000",
                dashedFormat = "000-000-0000",
                parensFormat = "(000) 000-0000",
                dottedFormat = "000.000.0000",
                spacedIntlFormat = "+1 000 000 0000",
                lineTypeHint = "Invalid / Empty"
            )
        }

        var countryCode = "1"
        var region = "US / Canada (Default)"
        var national = digits

        if (hasLeadingPlus || digits.length > 10) {
            val matched = countryDialPrefixes.firstOrNull { digits.startsWith(it.first) }
            if (matched != null) {
                countryCode = matched.first
                region = matched.second
                national = digits.removePrefix(countryCode).ifEmpty { digits }
            } else if (digits.length > 10) {
                countryCode = digits.take(digits.length - 10)
                region = "International (+$countryCode)"
                national = digits.takeLast(10)
            }
        } else if (digits.length == 10) {
            countryCode = "1"
            region = "US / Canada (NANP)"
            national = digits
        }

        val e164 = "+$countryCode$national"
        val fullDigits = "$countryCode$national"

        val (dashed, parens, dotted, spacedIntl) = if (national.length == 10) {
            val area = national.substring(0, 3)
            val exch = national.substring(3, 6)
            val sub = national.substring(6, 10)
            listOf(
                "$area-$exch-$sub",
                "($area) $exch-$sub",
                "$area.$exch.$sub",
                "+$countryCode $area $exch $sub"
            )
        } else if (national.length >= 7) {
            val p1 = national.take(3)
            val p2 = national.drop(3).take(3)
            val p3 = national.drop(6)
            listOf(
                "$p1-$p2-$p3",
                "($p1) $p2-$p3",
                "$p1.$p2.$p3",
                "+$countryCode $p1 $p2 $p3"
            )
        } else {
            listOf(national, national, national, "+$countryCode $national")
        }

        val lineHint = when {
            national.startsWith("800") || national.startsWith("888") || national.startsWith("877") -> "Toll-Free Commercial Line"
            national.startsWith("900") -> "Premium Rate Line"
            digits.length in 10..15 -> "Valid ITU-T E.164 Length (${digits.length} digits)"
            else -> "Non-Standard Length (${digits.length} digits)"
        }

        return PhoneFormatBreakdown(
            rawInput = raw,
            e164 = e164,
            digitsOnly = fullDigits,
            countryCode = countryCode,
            detectedRegion = region,
            nationalDigits = national,
            dashedFormat = dashed,
            parensFormat = parens,
            dottedFormat = dotted,
            spacedIntlFormat = spacedIntl,
            lineTypeHint = lineHint
        )
    }

    fun generateUsernamePermutations(username: String): List<String> {
        val clean = username.trim().removePrefix("@")
        if (clean.isEmpty()) return emptyList()
        val baseNoSeparators = clean.replace(".", "").replace("_", "").replace("-", "")
        return linkedSetOf(
            clean,
            baseNoSeparators,
            "${clean}_",
            "_$clean",
            "${clean}official",
            "real$baseNoSeparators",
            "$baseNoSeparators.dev",
            "${baseNoSeparators}hq"
        ).filter { it.isNotBlank() && it != clean }.take(6)
    }

    fun buildDorkUrls(
        targetInput: String,
        mode: ReconMode,
        enabledAddons: List<DorkAddonTemplate>,
        engine: SearchEngine,
        siteRestriction: String = "",
        excludeTerms: String = ""
    ): List<GeneratedDorkUrl> {
        val cleanTarget = targetInput.trim()
        if (cleanTarget.isEmpty()) return emptyList()

        val emailInfo = if (mode == ReconMode.EMAIL) parseEmail(cleanTarget) else null
        val phoneInfo = if (mode == ReconMode.PHONE) parsePhone(cleanTarget) else null
        val cleanUser = if (mode == ReconMode.USERNAME) cleanTarget.removePrefix("@") else cleanTarget

        return enabledAddons.map { addon ->
            var query = addon.queryTemplate
                .replace("{target}", if (mode == ReconMode.USERNAME) cleanUser else cleanTarget)

            if (emailInfo != null) {
                query = query
                    .replace("{domain}", emailInfo.domain)
                    .replace("{user}", emailInfo.baseUserWithoutTag)
                    .replace("{local}", emailInfo.localPart)
            }
            if (phoneInfo != null) {
                query = query
                    .replace("{phone_e164}", phoneInfo.e164)
                    .replace("{phone_digits}", phoneInfo.digitsOnly)
                    .replace("{phone_national}", phoneInfo.nationalDigits)
                    .replace("{phone_dashed}", phoneInfo.dashedFormat)
                    .replace("{phone_parens}", phoneInfo.parensFormat)
                    .replace("{phone_dotted}", phoneInfo.dottedFormat)
                    .replace("{phone_spaced}", phoneInfo.spacedIntlFormat)
            }

            if (siteRestriction.isNotBlank()) {
                val cleanSite = siteRestriction.trim().removePrefix("site:")
                query = "site:$cleanSite ($query)"
            }
            if (excludeTerms.isNotBlank()) {
                val exclusions = excludeTerms.trim().split(Regex("\\s+")).joinToString(" ") {
                    if (it.startsWith("-")) it else "-$it"
                }
                query = "$query $exclusions"
            }

            val encodedUrl = buildSearchUrl(engine, query)
            GeneratedDorkUrl(
                addonId = addon.id,
                title = addon.title,
                categoryTag = addon.categoryTag,
                description = addon.description,
                rawDorkQuery = query,
                encodedSearchUrl = encodedUrl,
                engine = engine
            )
        }
    }

    fun buildSearchUrl(engine: SearchEngine, rawDorkQuery: String): String {
        return Uri.parse(engine.baseUrl)
            .buildUpon()
            .appendQueryParameter(engine.queryParam, rawDorkQuery)
            .build()
            .toString()
    }

    fun md5Hex(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val digest = md.digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
