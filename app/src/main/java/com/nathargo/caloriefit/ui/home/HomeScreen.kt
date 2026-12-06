package com.nathargo.caloriefit.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val hourFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun HomeScreen(
    onOpenSources: () -> Unit,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Accueil", style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = onOpenSources) { Text("Sources") }
        }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Pas", "${today.steps}", Modifier.weight(1f))
                MetricCard(
                    "Distance",
                    String.format(Locale.FRANCE, "%.2f km", today.distanceMeters / 1000.0),
                    Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard(
                    "Calories actives",
                    String.format(Locale.FRANCE, "%.0f kcal", today.activeKcal),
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
                "Aucune donnée aujourd'hui. Les tuiles apparaîtront dès que Health Connect recevra des données.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        state.bmrKcalPerDay?.let { bmr ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Métabolisme de base", style = MaterialTheme.typography.titleMedium)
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
                    Text("Activités du jour", style = MaterialTheme.typography.titleMedium)
                    state.sessionsToday.forEach { session ->
                        val start = session.startTime.atZone(ZoneId.systemDefault())
                        val end = session.endTime.atZone(ZoneId.systemDefault())
                        Text(
                            "${session.title ?: "Activité"} · " +
                                "${hourFormatter.format(start)}–${hourFormatter.format(end)}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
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
