package com.nathargo.caloriefit.ui.activities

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nathargo.caloriefit.CalorieFitApplication
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayHourFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")

@Composable
fun ActivitiesScreen(
    app: CalorieFitApplication,
    modifier: Modifier = Modifier,
) {
    val viewModel: ActivitiesViewModel = viewModel(factory = ActivitiesViewModel.Factory)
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
        ) {
            Text("Dépense calorique", style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = viewModel::refresh) { Text("Actualiser") }
        }
        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.tertiary)
        }
        if (state.loading) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
        }
        state.weightUsedKg?.let { weight ->
            Text(
                "Poids utilisé : ${String.format(Locale.FRANCE, "%.1f", weight)} kg" +
                    (state.bmrKcalPerDay?.let {
                        " · BMR ${String.format(Locale.FRANCE, "%.0f", it)} kcal/j"
                    } ?: ""),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.sessionRows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            SessionCard(row, app.healthConnectManager::exerciseTypeLabel)
        }
    }
}

@Composable
private fun SessionCard(row: SessionRow, typeLabel: (Int) -> String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val zone = ZoneId.systemDefault()
            Text(
                text = "${row.detail.title ?: typeLabel(row.detail.exerciseType)} · " +
                    "${dayHourFormatter.format(row.detail.startTime.atZone(zone))} → " +
                    "${dayHourFormatter.format(row.detail.endTime.atZone(zone))}",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${typeLabel(row.detail.exerciseType)} · ${row.durationMinutes} min · " +
                    "origine ${row.detail.origin}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (row.detail.distanceMeters > 0.0 || row.detail.steps > 0L) {
                Text(
                    text = "Distance ${String.format(Locale.FRANCE, "%.2f km", row.detail.distanceMeters / 1000.0)}" +
                        if (row.detail.steps > 0L) " · ${row.detail.steps} pas" else "",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Text(
                text = "Calories brut : ${row.kcalBrut?.let { String.format(Locale.FRANCE, "%.0f kcal", it) } ?: "?"}" +
                    " · net : ${row.kcalNet?.let { String.format(Locale.FRANCE, "%.0f kcal", it) } ?: "?"}" +
                    " · HC : ${row.hcKcal?.let { String.format(Locale.FRANCE, "%.0f kcal", it) } ?: "?"}",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
