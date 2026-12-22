package io.github.adityasinghmann.devpulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.adityasinghmann.devpulse.domain.Metric
import io.github.adityasinghmann.devpulse.domain.Platform
import io.github.adityasinghmann.devpulse.domain.PlatformSnapshot
import io.github.adityasinghmann.devpulse.domain.StreakStats
import io.github.adityasinghmann.devpulse.ui.theme.DevPulseTheme
import io.github.adityasinghmann.devpulse.ui.theme.accent

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun StreakCard(stats: StreakStats, modifier: Modifier = Modifier) {
    SectionCard(title = "Combined streak", modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "\uD83D\uDD25 ${stats.current}",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (stats.current == 1) "day" else "days",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        MetricRow(
            listOf(
                Metric("Today", stats.today.toString()),
                Metric("Longest", stats.longest.toString()),
                Metric("Active days", stats.activeDays.toString()),
            ),
        )
    }
}

@Composable
fun PlatformCard(snapshot: PlatformSnapshot, modifier: Modifier = Modifier) {
    val accent = snapshot.platform.accent()
    SectionCard(title = snapshot.platform.displayName, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(accent, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "@${snapshot.handle}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(snapshot.headline, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(snapshot.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (snapshot.metrics.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            MetricRow(snapshot.metrics)
        }
    }
}

@Composable
fun MetricRow(metrics: List<Metric>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        metrics.forEach { metric ->
            Column(Modifier.weight(1f)) {
                Text(
                    metric.value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    metric.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PlatformCardPreview() {
    DevPulseTheme(darkTheme = true) {
        PlatformCard(
            PlatformSnapshot(
                platform = Platform.LEETCODE,
                handle = "your_handle",
                headline = "412 solved",
                subtitle = "Global rank #98,231",
                metrics = listOf(Metric("Easy", "160"), Metric("Medium", "210"), Metric("Hard", "42"), Metric("Contest", "1712")),
                syncedAtMillis = 0L,
            ),
        )
    }
}
