package io.github.adityasinghmann.devpulse.ui

import io.github.adityasinghmann.devpulse.data.repository.DevPulseRepository
import io.github.adityasinghmann.devpulse.domain.DashboardData
import io.github.adityasinghmann.devpulse.domain.Handles
import io.github.adityasinghmann.devpulse.domain.Platform
import io.github.adityasinghmann.devpulse.domain.StreakStats
import io.github.adityasinghmann.devpulse.domain.SyncReport
import io.github.adityasinghmann.devpulse.ui.dashboard.DashboardViewModel
import io.github.adityasinghmann.devpulse.work.StreakNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-21T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 21)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `no handles shows empty state and never syncs`() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = DashboardViewModel(repo, clock)
        backgroundScope.launch { vm.state.collect {} }

        assertFalse(vm.state.value.hasHandles)
        assertEquals(0, repo.syncCalls)
    }

    @Test
    fun `streak is computed from stored activity`() = runTest(dispatcher) {
        val repo = FakeRepository().apply {
            data.value = DashboardData(activity = mapOf(today to 2, today.minusDays(1) to 1, today.minusDays(2) to 4))
        }
        val vm = DashboardViewModel(repo, clock)
        backgroundScope.launch { vm.state.collect {} }

        assertEquals(StreakStats(current = 3, longest = 3, activeDays = 3, today = 2), vm.state.value.streak)
    }

    @Test
    fun `opening with handles syncs and surfaces per-platform failures`() = runTest(dispatcher) {
        val repo = FakeRepository().apply {
            handlesFlow.value = Handles(github = "octo", leetcode = "coder")
            nextReport = SyncReport(
                attempted = setOf(Platform.GITHUB, Platform.LEETCODE),
                failures = mapOf(Platform.LEETCODE to "Handle not found"),
            )
        }
        val vm = DashboardViewModel(repo, clock)
        backgroundScope.launch { vm.state.collect {} }

        assertEquals(1, repo.syncCalls)
        assertEquals(listOf("LeetCode: Handle not found"), vm.state.value.errors)
        assertFalse(vm.state.value.isRefreshing)

        vm.dismissErrors()
        assertTrue(vm.state.value.errors.isEmpty())
    }

    @Test
    fun `changing handles triggers another sync`() = runTest(dispatcher) {
        val repo = FakeRepository().apply { handlesFlow.value = Handles(github = "octo") }
        val vm = DashboardViewModel(repo, clock)
        backgroundScope.launch { vm.state.collect {} }

        repo.saveHandles(Handles(github = "octo", codeforces = "tourist"))
        assertEquals(2, repo.syncCalls)
    }

    @Test
    fun `reminder fires only in the evening, once, for a live streak with nothing today`() {
        val atRisk = StreakStats(current = 5, today = 0)
        val day = today.toEpochDay()
        assertTrue(StreakNotifier.shouldNotify(atRisk, LocalTime.of(19, 30), day, lastReminderDay = day - 1))
        assertFalse(StreakNotifier.shouldNotify(atRisk, LocalTime.of(18, 59), day, day - 1))
        assertFalse(StreakNotifier.shouldNotify(atRisk, LocalTime.of(21, 0), day, lastReminderDay = day))
        assertFalse(StreakNotifier.shouldNotify(atRisk.copy(today = 1), LocalTime.of(21, 0), day, day - 1))
        assertFalse(StreakNotifier.shouldNotify(StreakStats(), LocalTime.of(21, 0), day, day - 1))
    }
}

private class FakeRepository : DevPulseRepository {
    val handlesFlow = MutableStateFlow(Handles())
    val data = MutableStateFlow(DashboardData())
    var nextReport = SyncReport(emptySet(), emptyMap())
    var syncCalls = 0

    override val handles = handlesFlow
    override val dashboard = data
    override suspend fun saveHandles(handles: Handles) {
        handlesFlow.value = handles
    }

    override suspend fun sync(): SyncReport {
        syncCalls++
        return nextReport
    }

    override suspend fun streak() = StreakStats()
}
