package com.example.data.remote

import android.util.Xml
import com.example.domain.RepoCommit
import com.example.domain.RepoRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/**
 * Fetches public GitHub commits and releases via Atom feeds (`commits/main.atom` and `releases.atom`)
 * so checking for repository updates never hits the strict 60 req/hr unauthenticated
 * `api.github.com` rate limit (HTTP 403 on shared mobile/emulator IPs).
 */
class GitHubFeedClient(
    private val okHttpClient: OkHttpClient,
) {
    suspend fun fetchCommitsAtom(
        owner: String,
        repo: String,
        branch: String,
    ): Result<List<RepoCommit>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeOwner = owner.trim()
            val safeRepo = repo.trim()
            val safeBranch = branch.trim().ifBlank { "main" }
            val url = "https://github.com/$safeOwner/$safeRepo/commits/$safeBranch.atom"
            val xml = fetchText(url)
            parseCommitsAtom(xml, safeOwner, safeRepo)
        }
    }

    suspend fun fetchReleasesAtom(
        owner: String,
        repo: String,
    ): Result<RepoRelease?> = withContext(Dispatchers.IO) {
        runCatching {
            val safeOwner = owner.trim()
            val safeRepo = repo.trim()
            val url = "https://github.com/$safeOwner/$safeRepo/releases.atom"
            val xml = fetchText(url)
            parseLatestReleaseAtom(xml, safeOwner, safeRepo)
        }
    }

    suspend fun fetchRawReadme(
        owner: String,
        repo: String,
        branch: String,
    ): String = withContext(Dispatchers.IO) {
        val url = "https://raw.githubusercontent.com/${owner.trim()}/${repo.trim()}/${branch.trim().ifBlank { "main" }}/README.md"
        runCatching { fetchText(url) }.getOrDefault("")
    }

    private fun fetchText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/atom+xml,application/xml,text/plain;q=0.9,*/*;q=0.8")
            .header("User-Agent", "NAC-Unchained-Manager-Android")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code} (${url.substringAfter("github.com/")})")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun parseCommitsAtom(xml: String, owner: String, repo: String): List<RepoCommit> {
        if (xml.isBlank()) return emptyList()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val commits = mutableListOf<RepoCommit>()
        var inEntry = false
        var currentTag = ""
        var sha = ""
        var title = ""
        var author = ""
        var updated = ""
        var link = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "entry") {
                        inEntry = true
                        sha = ""
                        title = ""
                        author = ""
                        updated = ""
                        link = ""
                    } else if (inEntry && currentTag == "link") {
                        val href = parser.getAttributeValue(null, "href").orEmpty()
                        if (href.isNotBlank()) link = href
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val text = parser.text.orEmpty()
                        when (currentTag) {
                            "id" -> {
                                // Example: tag:github.com,2008:Grit::Commit/<40-char-sha>
                                val candidate = text.substringAfterLast('/')
                                if (candidate.isNotBlank()) sha = candidate.trim()
                            }
                            "title" -> title += text
                            "name" -> author += text
                            "updated" -> updated += text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        val cleanSha = sha.trim()
                        if (cleanSha.isNotBlank()) {
                            commits.add(
                                RepoCommit(
                                    sha = cleanSha,
                                    shortSha = cleanSha.take(7),
                                    message = title.trim().ifBlank { "Commit" },
                                    author = author.trim().ifBlank { owner },
                                    dateIso = updated.trim(),
                                    htmlUrl = link.ifBlank { "https://github.com/$owner/$repo/commit/$cleanSha" },
                                )
                            )
                        }
                        inEntry = false
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return commits.take(15)
    }

    private fun parseLatestReleaseAtom(xml: String, owner: String, repo: String): RepoRelease? {
        if (xml.isBlank()) return null
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var inEntry = false
        var currentTag = ""
        var tagId = ""
        var title = ""
        var content = ""
        var updated = ""
        var link = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "entry") {
                        inEntry = true
                        tagId = ""
                        title = ""
                        content = ""
                        updated = ""
                        link = ""
                    } else if (inEntry && currentTag == "link") {
                        val href = parser.getAttributeValue(null, "href").orEmpty()
                        if (href.isNotBlank()) link = href
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val text = parser.text.orEmpty()
                        when (currentTag) {
                            "id" -> tagId += text
                            "title" -> title += text
                            "content" -> content += text
                            "updated" -> updated += text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        val tagName = tagId.substringAfterLast('/').trim().ifBlank { title.trim() }
                        val cleanBody = content
                            .replace(Regex("<[^>]+>"), " ")
                            .replace(Regex("\\s+"), " ")
                            .trim()
                        if (tagName.isNotBlank()) {
                            return RepoRelease(
                                tagName = tagName,
                                name = title.trim().ifBlank { tagName },
                                body = cleanBody,
                                publishedAt = updated.trim(),
                                htmlUrl = link.ifBlank { "https://github.com/$owner/$repo/releases" },
                            )
                        }
                        inEntry = false
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return null
    }
}
