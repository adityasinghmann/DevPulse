package io.github.adityasinghmann.devpulse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.adityasinghmann.devpulse.domain.RatingPoint
import io.github.adityasinghmann.devpulse.ui.theme.HeatmapGreens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Maps a day's activity count to a heatmap bucket: 0 = empty, 1..4 = darker to brighter green. */
fun heatLevel(count: Int): Int = when {
    count <= 0 -> 0
    count <= 2 -> 1
    count <= 5 -> 2
    count <= 9 -> 3
    else -> 4
}

/**
 * GitHub-style contribution grid drawn on a single Canvas (one draw pass instead of ~140
 * composables). Columns are weeks (Monday first), the last column contains [today].
 */
@Composable
fun ContributionHeatmap(
    activity: Map<LocalDate, Int>,
    today: LocalDate,
    modifier: Modifier = Modifier,
    weeks: Int = 20,
) {
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val start = remember(today, weeks) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((weeks - 1).toLong())
    }
    val activeDays = activity.count { (day, count) -> count > 0 && !day.isBefore(start) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(weeks / 7f)
            .semantics { contentDescription = "Activity heatmap, $activeDays active days in the last $weeks weeks" },
    ) {
        val gap = 3.dp.toPx()
        val cell = (size.width - gap * (weeks - 1)) / weeks
        var day = start
        while (!day.isAfter(today)) {
            val offset = ChronoUnit.DAYS.between(start, day).toInt()
            val col = offset / 7
            val row = day.dayOfWeek.value - 1
            val level = heatLevel(activity[day] ?: 0)
            drawRoundRect(
                color = if (level == 0) emptyColor else HeatmapGreens[level - 1],
                topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.2f),
            )
            day = day.plusDays(1)
        }
    }
}

/** Codeforces rating history as a line chart with the current point highlighted. */
@Composable
fun RatingChart(
    points: List<RatingPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) {
        Text(
            "Play two rated contests to see your rating curve.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val min = points.minOf { it.rating }
    val max = points.maxOf { it.rating }
    val gridColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier) {
        Row {
            Text(
                "Peak $max  ·  Now ${points.last().rating}  ·  Low $min",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .semantics { contentDescription = "Rating chart from ${points.first().rating} to ${points.last().rating}" },
        ) {
            val range = (max - min).coerceAtLeast(1).toFloat()
            val pad = 6.dp.toPx()
            val usableH = size.height - pad * 2
            val stepX = size.width / (points.size - 1)
            fun y(rating: Int) = pad + usableH * (1f - (rating - min) / range)

            for (i in 0..3) {
                val gy = pad + usableH * i / 3f
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }

            val path = Path()
            points.forEachIndexed { i, p ->
                val x = i * stepX
                if (i == 0) path.moveTo(x, y(p.rating)) else path.lineTo(x, y(p.rating))
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawCircle(
                color = lineColor,
                radius = 5.dp.toPx(),
                center = Offset((points.size - 1) * stepX, y(points.last().rating)),
            )
        }
    }
}
