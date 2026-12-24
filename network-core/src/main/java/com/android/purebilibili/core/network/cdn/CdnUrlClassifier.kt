package com.android.purebilibili.core.network.cdn

import java.net.URI

private val ipv4HostRegex = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}$")

private val localHosts = setOf("127.0.0.1", "localhost", "[::1]", "::1")
private val pcdnHostSuffixes = listOf(
    "szbdyd.com",
    "mountaintoys.cn",
    "qrstuvwxyzab.com",
    "zhenidc.cn",
)

object CdnUrlClassifier {
    fun hostOf(url: String): String =
        runCatching { URI(url).host.orEmpty().lowercase().trimEnd('.') }.getOrDefault("")

    fun isRiskyHost(host: String): Boolean {
        val normalized = host.trim().lowercase().trimEnd('.')
        return normalized.contains("mcdn") ||
            normalized.contains("pcdn") ||
            normalized.contains("gotcha") ||
            pcdnHostSuffixes.any { normalized == it || normalized.endsWith(".$it") } ||
            ipv4HostRegex.matches(normalized)
    }

    fun isRiskyUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return true
        val host = (uri.host ?: url.substringAfter("://", "").substringBefore("/").substringBefore(":")).lowercase()
        if (host.isBlank() || isRiskyHost(host)) return true
        if (uri.rawQuery.orEmpty().split('&').any { it == "os=mcdn" || it == "os=bcache" }) return true
        return uri.port != -1 && uri.port != 80 && uri.port != 443
    }

    // Keep the original signed URLs and codec. Never send a local playback URL
    // to a different host and keep the original fallback if all mirrors are risky.
    fun selectPreferredMediaUrl(baseUrl: String, backupUrls: List<String>?): String {
        if (baseUrl.isNotBlank() && (backupUrls.isNullOrEmpty() || !isRiskyUrl(baseUrl))) return baseUrl
        return orderedMediaUrls(baseUrl, backupUrls).firstOrNull().orEmpty()
    }

    fun orderedMediaUrls(primary: String?, alternatives: List<String>?): List<String> {
        val urls = (listOfNotNull(primary) + alternatives.orEmpty()).filter { it.isNotBlank() }.distinct()
        if (urls.size < 2) return urls
        if (!urls.first().isRemote()) return listOf(urls.first())
        val (normal, fallback) = urls.filter { it.isRemote() }.partition { !isRiskyUrl(it) }
        return normal + fallback
    }

    private fun String.isRemote(): Boolean =
        (startsWith("https://", true) || startsWith("http://", true)) &&
            hostOf(this) !in localHosts

    /**
     * Returns ordered, deduplicated URLs suitable for DASH multi-<BaseURL> native failover.
     * Keep the preferred URL and add clean mirrors on distinct hosts up to [maxUrls].
     */
    fun collectOrderedDashBaseUrls(
        primaryUrl: String,
        baseUrl: String,
        backupUrls: List<String>?,
        maxUrls: Int = 3,
    ): List<String> {
        val raw = (listOf(primaryUrl, baseUrl) + backupUrls.orEmpty())
            .map { it.trim() }
            .filter { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
            .distinct()
        if (raw.isEmpty()) return emptyList()
        val first = raw.first()
        if (!first.isRemote()) return listOf(first)
        val remainingClean = raw.drop(1).filter { it.isRemote() && !isRiskyUrl(it) }
        val ordered = buildList {
            add(first)
            val seenHosts = linkedSetOf(hostOf(first))
            for (candidate in remainingClean) {
                if (size >= maxUrls) break
                val host = hostOf(candidate)
                if (host.isNotBlank() && seenHosts.add(host)) {
                    add(candidate)
                }
            }
        }
        return ordered
    }
}
