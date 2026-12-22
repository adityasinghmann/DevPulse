package io.github.adityasinghmann.devpulse.data

import io.github.adityasinghmann.devpulse.data.remote.CfProblemDto
import io.github.adityasinghmann.devpulse.data.remote.CfRatingChangeDto
import io.github.adityasinghmann.devpulse.data.remote.CfSubmissionDto
import io.github.adityasinghmann.devpulse.data.remote.CfUserDto
import io.github.adityasinghmann.devpulse.data.remote.GitHubEventDto
import io.github.adityasinghmann.devpulse.data.remote.GitHubRepoDto
import io.github.adityasinghmann.devpulse.data.remote.GitHubUserDto
import io.github.adityasinghmann.devpulse.data.remote.LcCalendar
import io.github.adityasinghmann.devpulse.data.remote.LcContestRanking
import io.github.adityasinghmann.devpulse.data.remote.LcDifficultyCount
import io.github.adityasinghmann.devpulse.data.remote.LcProfile
import io.github.adityasinghmann.devpulse.data.remote.LcSubmitStats
import io.github.adityasinghmann.devpulse.data.remote.LcUser
import io.github.adityasinghmann.devpulse.data.repository.Mappers
import io.github.adityasinghmann.devpulse.domain.Platform
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MappersTest {

    private val ist: ZoneId = ZoneId.of("Asia/Kolkata")

    @Test
    fun `leetcode calendar keys are utc midnights`() {
        // 1734739200 = 2024-12-21T00:00Z, 1734825600 = 2024-12-22T00:00Z
        val days = Mappers.leetCodeDaily("""{"1734739200": 3, "1734825600":1}""")
        assertEquals(mapOf(LocalDate.of(2024, 12, 21) to 3, LocalDate.of(2024, 12, 22) to 1), days)
    }

    @Test
    fun `leetcode calendar tolerates empty and garbage input`() {
        assertTrue(Mappers.leetCodeDaily("").isEmpty())
        assertTrue(Mappers.leetCodeDaily("{}").isEmpty())
        assertTrue(Mappers.leetCodeDaily("not json").isEmpty())
    }

    @Test
    fun `codeforces activity uses the local day`() {
        // 2024-12-20T20:00Z is already 2024-12-21 01:30 in India
        val subs = listOf(submission(1734724800, "OK"), submission(1734724800 + 60, "WRONG_ANSWER"))
        assertEquals(mapOf(LocalDate.of(2024, 12, 21) to 2), Mappers.codeforcesDaily(subs, ist))
        assertEquals(mapOf(LocalDate.of(2024, 12, 20) to 2), Mappers.codeforcesDaily(subs, ZoneOffset.UTC))
    }

    @Test
    fun `codeforces solved counts each accepted problem once`() {
        val subs = listOf(
            submission(1, "OK", contestId = 1900, index = "A"),
            submission(2, "OK", contestId = 1900, index = "A"),
            submission(3, "WRONG_ANSWER", contestId = 1900, index = "B"),
            submission(4, "OK", contestId = 1900, index = "C"),
            submission(5, null, contestId = 1901, index = "A"),
        )
        assertEquals(2, Mappers.codeforcesSolvedCount(subs))
    }

    @Test
    fun `codeforces snapshot handles unrated users`() {
        val snap = Mappers.codeforcesSnapshot(CfUserDto(handle = "newbie"), emptyList(), emptyList(), 0L)
        assertEquals(Platform.CODEFORCES, snap.platform)
        assertEquals("Unrated", snap.headline)
        assertEquals("No contests yet", snap.subtitle)
    }

    @Test
    fun `rating points are sorted by time`() {
        val points = Mappers.ratingPoints(
            listOf(
                CfRatingChangeDto(2, "Round 2", 200, 1450),
                CfRatingChangeDto(1, "Round 1", 100, 1400),
            ),
        )
        assertEquals(listOf(1400, 1450), points.map { it.rating })
    }

    @Test
    fun `github snapshot ignores forks for stars and language`() {
        val snap = Mappers.githubSnapshot(
            GitHubUserDto(login = "octo", name = null, publicRepos = 3, followers = 7),
            listOf(
                GitHubRepoDto("a", stars = 5, language = "Kotlin"),
                GitHubRepoDto("b", stars = 2, language = "Kotlin"),
                GitHubRepoDto("fork", stars = 100, language = "C", fork = true),
            ),
            0L,
        )
        assertEquals("3 repos", snap.headline)
        assertEquals("octo", snap.subtitle)
        assertEquals("7", snap.metrics.first { it.label == "Stars" }.value)
        assertEquals("Kotlin", snap.metrics.first { it.label == "Top language" }.value)
    }

    @Test
    fun `github events group by local day and skip bad timestamps`() {
        val events = listOf(
            GitHubEventDto("PushEvent", "2024-12-21T05:00:00Z"),
            GitHubEventDto("PushEvent", "2024-12-21T06:00:00Z"),
            GitHubEventDto("WatchEvent", "garbage"),
        )
        assertEquals(mapOf(LocalDate.of(2024, 12, 21) to 2), Mappers.githubDaily(events, ist))
    }

    @Test
    fun `leetcode snapshot reads difficulty buckets`() {
        val user = LcUser(
            username = "coder",
            profile = LcProfile(ranking = 98231),
            submitStatsGlobal = LcSubmitStats(
                listOf(
                    LcDifficultyCount("All", 412),
                    LcDifficultyCount("Easy", 160),
                    LcDifficultyCount("Medium", 210),
                    LcDifficultyCount("Hard", 42),
                ),
            ),
            userCalendar = LcCalendar(),
        )
        val snap = Mappers.leetCodeSnapshot(user, LcContestRanking(rating = 1711.6), 0L)
        assertEquals("412 solved", snap.headline)
        assertEquals("Global rank #98,231", snap.subtitle)
        assertEquals("1712", snap.metrics.first { it.label == "Contest" }.value)
    }

    private fun submission(seconds: Long, verdict: String?, contestId: Int = 1, index: String = "A") =
        CfSubmissionDto(id = seconds, creationTimeSeconds = seconds, verdict = verdict, problem = CfProblemDto(contestId, index))
}
