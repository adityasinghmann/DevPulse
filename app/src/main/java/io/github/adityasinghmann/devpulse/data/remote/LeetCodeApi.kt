package io.github.adityasinghmann.devpulse.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

/** LeetCode's public GraphQL endpoint (the same one leetcode.com's profile page uses). */
interface LeetCodeApi {

    @Headers("Referer: https://leetcode.com")
    @POST("graphql")
    suspend fun query(@Body body: GraphQlRequest): LeetCodeResponse

    companion object {
        val PROFILE_QUERY = """
            query userProfile(${'$'}username: String!) {
              matchedUser(username: ${'$'}username) {
                username
                profile { ranking }
                submitStatsGlobal { acSubmissionNum { difficulty count } }
                userCalendar { streak totalActiveDays submissionCalendar }
              }
              userContestRanking(username: ${'$'}username) {
                rating
                attendedContestsCount
                topPercentage
              }
            }
        """.trimIndent()

        fun profileRequest(username: String) =
            GraphQlRequest(query = PROFILE_QUERY, variables = mapOf("username" to username))
    }
}

@Serializable
data class GraphQlRequest(val query: String, val variables: Map<String, String>)

@Serializable
data class LeetCodeResponse(val data: LeetCodeData? = null)

@Serializable
data class LeetCodeData(
    val matchedUser: LcUser? = null,
    val userContestRanking: LcContestRanking? = null,
)

@Serializable
data class LcUser(
    val username: String,
    val profile: LcProfile? = null,
    val submitStatsGlobal: LcSubmitStats? = null,
    val userCalendar: LcCalendar? = null,
)

@Serializable
data class LcProfile(val ranking: Int? = null)

@Serializable
data class LcSubmitStats(val acSubmissionNum: List<LcDifficultyCount> = emptyList())

@Serializable
data class LcDifficultyCount(val difficulty: String, val count: Int)

/** submissionCalendar is a JSON *string*: {"<utc-epoch-seconds-of-day>": count, ...} */
@Serializable
data class LcCalendar(
    val streak: Int = 0,
    val totalActiveDays: Int = 0,
    val submissionCalendar: String = "{}",
)

@Serializable
data class LcContestRanking(
    val rating: Double? = null,
    val attendedContestsCount: Int? = null,
    val topPercentage: Double? = null,
)
