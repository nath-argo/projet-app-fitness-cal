package com.nathargo.caloriefit.ui.sources

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.hc.OriginReport
import com.nathargo.caloriefit.data.hc.OriginTypeStat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val instantFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

private fun formatInstant(instant: Instant?): String =
    instant?.let { instantFormatter.format(it) } ?: "?"

@Composable
fun SourcesScreen(
    manager: HealthConnectManager,
    modifier: Modifier = Modifier,
) {
    val viewModel: SourcesViewModel = viewModel(factory = SourcesViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted -> viewModel.onPermissionsResult(granted) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Sources & provenances",
            style = MaterialTheme.typography.headlineSmall,
        )
        AvailabilityCard(state)
        PermissionsCard(
            hasPermissions = state.hasPermissions,
            onRequest = { permissionLauncher.launch(manager.allPermissions) },
            onRefresh = viewModel::refresh,
        )
        StepsProbeCard(
            stepsAggregate = state.stepsAggregate,
            enabled = state.hasPermissions,
            onProbe = viewModel::insertStepsProbe,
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
        state.cartography.forEach { report ->
            OriginCard(report)
        }
    }
}

@Composable
private fun AvailabilityCard(state: SourcesUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = when {
                    state.isAvailable -> "Health Connect disponible"
                    state.sdkStatus == androidx.health.connect.client.HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                        "Health Connect doit être mis à jour"
                    else -> "Health Connect non installé sur cet appareil"
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Cartographie des provenances sur les 30 derniers jours : qui écrit quoi, à quels formats, avec quels noms de sessions (CDC §1).",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PermissionsCard(
    hasPermissions: Boolean,
    onRequest: () -> Unit,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (hasPermissions) "Permissions accordées" else "Permissions requises (lecture + écriture)",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!hasPermissions) {
                    Button(onClick = onRequest) { Text("Accorder les permissions") }
                }
                OutlinedButton(onClick = onRefresh) { Text("Actualiser") }
            }
        }
    }
}

@Composable
private fun StepsProbeCard(
    stepsAggregate: Long?,
    enabled: Boolean,
    onProbe: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Test de fusion des pas (D8)",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Insère 1 pas dans une fenêtre d'une minute, puis relit l'agrégat Health Connect " +
                    "pour observer si Google fusionne ou additionne nos enregistrements avec ceux du téléphone. " +
                    "Comparer l'agrégat avant/après et le détail dans Health Connect.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Agrégat 30 jours : ${stepsAggregate?.toString() ?: "?"} pas",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onProbe, enabled = enabled) {
                Text("Insérer un pas de test")
            }
        }
    }
}

@Composable
private fun OriginCard(report: OriginReport) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = report.packageName,
                style = MaterialTheme.typography.titleMedium,
            )
            if (report.typeStats.isEmpty()) {
                Text("Aucun enregistrement", style = MaterialTheme.typography.bodySmall)
            }
            report.typeStats.forEachIndexed { index, stat ->
                if (index > 0) HorizontalDivider()
                OriginTypeRow(stat)
            }
        }
    }
}

@Composable
private fun OriginTypeRow(stat: OriginTypeStat) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "${stat.label} · ${stat.count} enregistrement(s) · dernière écriture ${formatInstant(stat.lastSeen)}",
            style = MaterialTheme.typography.bodyLarge,
        )
        if (stat.samples.isNotEmpty()) {
            Text(
                text = "Exemples : ${stat.samples.joinToString(" · ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
