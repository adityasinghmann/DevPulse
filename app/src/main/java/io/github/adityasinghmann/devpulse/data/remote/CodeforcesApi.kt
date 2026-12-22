package io.github.adityasinghmann.devpulse.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Official Codeforces API: https://codeforces.com/apiHelp */
interface CodeforcesApi {

    @GET("user.info")
    suspend fun userInfo(@Query("handles") handle: String): CfResponse<List<CfUserDto>>

    @GET("user.rating")
    suspend fun rating(@Query("handle") handle: String): CfResponse<List<CfRatingChangeDto>>

    @GET("user.status")
    suspend fun submissions(
        @Query("handle") handle: String,
        @Query("from") from: Int = 1,
        @Query("count") count: Int = 1000,
    ): CfResponse<List<CfSubmissionDto>>
}

@Serializable
data class CfResponse<T>(
    val status: String,
    val comment: String? = null,
    val result: T? = null,
) {
    fun requireResult(): T =
        if (status == "OK" && result != null) result
        else throw IllegalStateException(comment ?: "Codeforces returned $status")
}

@Serializable
data class CfUserDto(
    val handle: String,
    val rating: Int? = null,
    val maxRating: Int? = null,
    val rank: String? = null,
    val maxRank: String? = null,
)

@Serializable
data class CfRatingChangeDto(
    val contestId: Int,
    val contestName: String,
    val ratingUpdateTimeSeconds: Long,
    val newRating: Int,
)

@Serializable
data class CfSubmissionDto(
    val id: Long,
    val creationTimeSeconds: Long,
    val verdict: String? = null,
    val problem: CfProblemDto,
)

@Serializable
data class CfProblemDto(
    val contestId: Int? = null,
    val index: String = "",
    val name: String = "",
)
