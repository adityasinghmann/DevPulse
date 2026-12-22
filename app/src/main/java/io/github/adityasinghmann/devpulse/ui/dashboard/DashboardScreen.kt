package io.github.adityasinghmann.devpulse.ui.dashboard

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.adityasinghmann.devpulse.domain.Platform
import io.github.adityasinghmann.devpulse.ui.components.ContributionHeatmap
import io.github.adityasinghmann.devpulse.ui.components.PlatformCard
import io.github.adityasinghmann.devpulse.ui.components.RatingChart
import io.github.adityasinghmann.devpulse.ui.components.SectionCard
import io.github.adityasinghmann.devpulse.ui.components.StreakCard
import io.github.adityasinghmann.devpulse.ui.theme.accent

@Composable
fun DashboardRoute(
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DashboardScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onDismissErrors = viewModel::dismissErrors,
        onOpenSettings = onOpenSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRefresh: () -> Unit,
    onDismissErrors: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DevPulse")
                        state.lastSyncedMillis?.let {
                            Text(
                                "Synced " + DateUtils.getRelativeTimeSpanString(it),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        if (state.loaded && !state.hasHandles) {
            EmptyState(onOpenSettings, Modifier.padding(padding))
            return@Scaffold
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.errors.isNotEmpty()) {
                    item(key = "errors") { ErrorBanner(state.errors, onDismissErrors) }
                }
                item(key = "streak") { StreakCard(state.streak) }
                item(key = "heatmap") {
                    SectionCard(title = "Last 20 weeks") {
                        ContributionHeatmap(activity = state.activity, today = state.today)
                    }
                }
                items(state.snapshots, key = { it.platform.name }) { snapshot ->
                    PlatformCard(snapshot)
                }
                if (state.snapshots.any { it.platform == Platform.CODEFORCES }) {
                    item(key = "rating") {
                        SectionCard(title = "Codeforces rating") {
                            RatingChart(points = state.rating, lineColor = Platform.CODEFORCES.accent())
                        }
                    }
                }
                if (state.snapshots.isEmpty() && !state.isRefreshing) {
                    item(key = "hint") {
                        Text(
                            "Pull down to sync your profiles.",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(errors: List<String>, onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                errors.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(
                    "Showing your last saved data.",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
            ) { Text("Dismiss") }
        }
    }
}

@Composable
private fun EmptyState(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("\uD83D\uDCC8", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(16.dp))
            Text("Track your coding in one place", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Add your GitHub, LeetCode and Codeforces handles to build a combined streak and heatmap.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onOpenSettings) { Text("Add handles") }
        }
    }
}
