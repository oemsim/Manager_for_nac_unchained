package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubRepoDto(
    val name: String,
    @Json(name = "full_name") val fullName: String,
    val description: String? = null,
    @Json(name = "stargazers_count") val stargazersCount: Int = 0,
    @Json(name = "open_issues_count") val openIssuesCount: Int = 0,
    @Json(name = "default_branch") val defaultBranch: String = "main",
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "pushed_at") val pushedAt: String? = null,
    val license: GitHubLicenseDto? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubLicenseDto(
    val name: String? = null,
    @Json(name = "spdx_id") val spdxId: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubContentDto(
    val name: String,
    val path: String,
    val sha: String = "",
    val type: String = "file", // "dir" or "file"
    val size: Long = 0L,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "download_url") val downloadUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubCommitItemDto(
    val sha: String,
    val commit: GitHubCommitDetailsDto,
    @Json(name = "html_url") val htmlUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubCommitDetailsDto(
    val message: String,
    val author: GitHubCommitAuthorDto? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubCommitAuthorDto(
    val name: String? = null,
    val date: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAssetDto(
    val name: String,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L,
)
