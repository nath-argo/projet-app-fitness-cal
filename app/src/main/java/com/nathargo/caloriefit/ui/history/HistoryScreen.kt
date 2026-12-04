package com.nathargo.caloriefit.ui.history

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

private fun fmt(value: Double, unit: String): String =
    String.format(Locale.FRANCE, "%.0f %s", value, unit)

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    val viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Historique (30 jours)",
            style = MaterialTheme.typography.headlineSmall,
        )
        state.message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        if (state.loading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        BmrCard(state)
        if (state.dailyTotals.isNotEmpty()) {
            DailyTotalsCard(state)
        }
        if (state.sessionRows.isNotEmpty()) {
            SessionsCard(state)
        }
    }
}

@Composable
private fun BmrCard(state: HistoryUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Métabolisme de base (calcul local)", style = MaterialTheme.typography.titleMedium)
            val bmr = state.bmrKcalPerDay
            if (bmr != null) {
                Text(
                    text = "${fmt(bmr, "kcal/jour")} — méthode : ${state.bmrMethod ?: "?"} (Katch-McArdle si % MG connu, sinon Mifflin-St Jeor)",
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Text(
                    text = "Renseignez le profil (onglet Profil) pour calculer le BMR ; à défaut, la valeur Health Connect est utilisée.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            state.hcBmrKcalPerDay?.let { hcBmr ->
                Text(
                    text = "Valeur Health Connect (Google) : ${fmt(hcBmr, "kcal/jour")}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            state.weightUsedKg?.let { weight ->
                Text(
                    text = "Poids utilisé pour les calculs : ${String.format(Locale.FRANCE, "%.1f", weight)} kg",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun DailyTotalsCard(state: HistoryUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Jours — pas, distance, calories (provenance Health Connect)", style = MaterialTheme.typography.titleMedium)
            state.dailyTotals.forEachIndexed { index, day ->
                if (index > 0) HorizontalDivider()
                Text(
                    text = "${dayFormatter.format(day.date)} · ${day.steps} pas · " +
                        String.format(Locale.FRANCE, "%.2f km", day.distanceMeters / 1000.0) +
                        " · actives ${fmt(day.activeKcal, "kcal")} · totales ${fmt(day.totalKcal, "kcal")}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun SessionsCard(state: HistoryUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Activités — estimation locale vs valeur Health Connect", style = MaterialTheme.typography.titleMedium)
            state.sessionRows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${row.info.title ?: "?"} · ${row.durationMinutes} min · MET ${row.met}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "Type ${row.info.exerciseType} · origine ${row.info.origin} · " +
                            "${dayFormatter.format(row.info.startTime.atZone(java.time.ZoneId.systemDefault()))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = buildString {
                            append("Estimation locale (net) : ")
                            append(row.estimatedNetKcal?.let { fmt(it, "kcal") } ?: "?")
                            append(" — valeur HC : ")
                            append(row.hcKcal?.let { fmt(it, "kcal") } ?: "?")
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
