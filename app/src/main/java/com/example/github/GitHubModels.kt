package com.example.github

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubUser(
    val login: String = "",
    val id: Long = 0L,
    @Json(name = "avatar_url") val avatarUrl: String = "",
    @Json(name = "html_url") val htmlUrl: String = "",
    val name: String? = null,
    val bio: String? = null,
    @Json(name = "public_repos") val publicRepos: Int = 0,
    @Json(name = "followers") val followers: Int = 0
)

@JsonClass(generateAdapter = true)
data class GitHubRepo(
    val id: Long = 0L,
    val name: String = "",
    @Json(name = "full_name") val fullName: String = "",
    val description: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "stargazers_count") val stargazersCount: Int = 0,
    val language: String? = null,
    val fork: Boolean = false,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateGistRequest(
    val description: String,
    val public: Boolean = true,
    val files: Map<String, GistFileContent>
)

@JsonClass(generateAdapter = true)
data class GistFileContent(
    val content: String
)

@JsonClass(generateAdapter = true)
data class GistResponse(
    val id: String = "",
    @Json(name = "html_url") val htmlUrl: String = "",
    val description: String? = null
)
