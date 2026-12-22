package io.github.adityasinghmann.devpulse.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

/** Public GitHub REST endpoints. No token needed (60 requests/hour per IP; one sync uses 3). */
interface GitHubApi {

    @Headers("Accept: application/vnd.github+json")
    @GET("users/{user}")
    suspend fun user(@Path("user") user: String): GitHubUserDto

    @Headers("Accept: application/vnd.github+json")
    @GET("users/{user}/repos")
    suspend fun repos(
        @Path("user") user: String,
        @Query("per_page") perPage: Int = 100,
        @Query("sort") sort: String = "pushed",
    ): List<GitHubRepoDto>

    /** Last 90 days of public events (max 300), used for the activity heatmap. */
    @Headers("Accept: application/vnd.github+json")
    @GET("users/{user}/events/public")
    suspend fun events(
        @Path("user") user: String,
        @Query("per_page") perPage: Int = 100,
    ): List<GitHubEventDto>
}

@Serializable
data class GitHubUserDto(
    val login: String,
    val name: String? = null,
    @SerialName("public_repos") val publicRepos: Int = 0,
    val followers: Int = 0,
)

@Serializable
data class GitHubRepoDto(
    val name: String,
    @SerialName("stargazers_count") val stars: Int = 0,
    val language: String? = null,
    val fork: Boolean = false,
)

@Serializable
data class GitHubEventDto(
    val type: String? = null,
    @SerialName("created_at") val createdAt: String,
)
