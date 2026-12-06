package com.nathargo.caloriefit.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val hourFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private const val STEPS_GOAL = 10_000f
private const val ACTIVE_KCAL_GOAL = 300f

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.tertiary)
        }
        if (state.loading) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
        }
        val today = state.today
        if (today != null) {
            // Anneaux de progression, style Google Fit : pas et calories actives.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RingCard(
                    label = "Pas",
                    value = formatInt(today.steps),
                    goalLabel = "Objectif ${formatInt(STEPS_GOAL.toLong())}",
                    progress = today.steps / STEPS_GOAL,
                    ringColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                RingCard(
                    label = "Calories actives",
                    value = String.format(Locale.FRANCE, "%.0f kcal", today.activeKcal),
                    goalLabel = "Objectif ${ACTIVE_KCAL_GOAL.toInt()} kcal",
                    progress = (today.activeKcal / ACTIVE_KCAL_GOAL).toFloat(),
                    ringColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
            // Détail par provenance : diagnostic du sur-comptage des pas.
            if (today.stepsByOrigin.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "Pas corrig\u00e9s \u00b7 source principale : ${today.mainStepOrigin ?: "?"}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        today.stepsByOrigin.entries.sortedByDescending { it.value }.forEach { (origin, steps) ->
                            Text(
                                "$origin \u00b7 ${formatInt(steps)} pas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard(
                    "Distance",
                    String.format(Locale.FRANCE, "%.2f km", today.distanceMeters / 1000.0),
                    Modifier.weight(1f),
                )
                MetricCard(
                    "Calories totales",
                    String.format(Locale.FRANCE, "%.0f kcal", today.totalKcal),
                    Modifier.weight(1f),
                )
            }
        } else if (!state.loading && state.message == null) {
            Text(
                "Aucune donn\u00e9e aujourd'hui. Les tuiles appara\u00eetront d\u00e8s que Health Connect recevra des donn\u00e9es.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        state.bmrKcalPerDay?.let { bmr ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("M\u00e9tabolisme de base", style = MaterialTheme.typography.titleMedium)
                    Text(
                        String.format(Locale.FRANCE, "%.0f kcal/jour", bmr),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
        if (state.sessionsToday.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Activit\u00e9s du jour", style = MaterialTheme.typography.titleMedium)
                    state.sessionsToday.forEach { session ->
                        val start = session.startTime.atZone(ZoneId.systemDefault())
                        val end = session.endTime.atZone(ZoneId.systemDefault())
                        Text(
                            "${session.title ?: "Activit\u00e9"} \u00b7 " +
                                "${hourFormatter.format(start)}\u2013${hourFormatter.format(end)}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RingCard(
    label: String,
    value: String,
    goalLabel: String,
    progress: Float,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f),
                contentAlignment = Alignment.Center,
            ) {
                ProgressRing(progress = progress, color = ringColor, modifier = Modifier.size(84.dp))
                Text(value, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(goalLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * clamped,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

private fun formatInt(value: Long): String =
    String.format(Locale.FRANCE, "%,d", value).replace('\u00a0', ' ')
