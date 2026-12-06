package com.nathargo.caloriefit.ui.body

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nathargo.caloriefit.domain.Sex
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())

@Composable
fun BodyScreen(modifier: Modifier = Modifier) {
    val viewModel: BodyViewModel = viewModel(factory = BodyViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Données corporelles", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Stocké localement, chiffré par le Keystore de l'appareil (AES-256-GCM). " +
                "L'âge est calculé et actualisé automatiquement depuis la date de naissance.",
            style = MaterialTheme.typography.bodySmall,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.sex == Sex.MALE,
                        onClick = { viewModel.onSexChange(Sex.MALE) },
                        label = { Text("Homme") },
                    )
                    FilterChip(
                        selected = state.sex == Sex.FEMALE,
                        onClick = { viewModel.onSexChange(Sex.FEMALE) },
                        label = { Text("Femme") },
                    )
                }
                OutlinedTextField(
                    value = state.birthDateText,
                    onValueChange = { viewModel.onFieldChange(BodyViewModel.FIELD_BIRTH_DATE, it) },
                    label = { Text("Date de naissance (AAAA-MM-JJ)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.ageYears?.let {
                    Text("Âge calculé : $it ans", style = MaterialTheme.typography.bodyLarge)
                }
                NumberField("Taille (cm)", state.heightText) {
                    viewModel.onFieldChange(BodyViewModel.FIELD_HEIGHT, it)
                }
                NumberField("Poids (kg)", state.weightText) {
                    viewModel.onFieldChange(BodyViewModel.FIELD_WEIGHT, it)
                }
                NumberField("% de masse grasse (optionnel)", state.bodyFatText) {
                    viewModel.onFieldChange(BodyViewModel.FIELD_BODY_FAT, it)
                }
                Button(onClick = viewModel::save) { Text("Enregistrer") }
                state.message?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Métabolisme de base", style = MaterialTheme.typography.titleMedium)
                val bmr = state.bmrKcalPerDay
                Text(
                    text = if (bmr != null) {
                        String.format(Locale.FRANCE, "%.0f kcal/jour (%s)", bmr, state.bmrMethod)
                    } else {
                        "Complétez date de naissance, taille et poids pour calculer le BMR."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                state.hcBmrKcalPerDay?.let {
                    Text(
                        text = "Valeur Health Connect : ${String.format(Locale.FRANCE, "%.0f", it)} kcal/jour",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (state.weightHistory.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Poids (Health Connect, 90 jours)", style = MaterialTheme.typography.titleMedium)
                    state.weightHistory.take(15).forEach { sample ->
                        Text(
                            "${dateFormatter.format(sample.time)} · " +
                                String.format(Locale.FRANCE, "%.1f kg", sample.kilograms),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }

        if (state.bodyFatHistory.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Masse grasse (Health Connect, 90 jours)", style = MaterialTheme.typography.titleMedium)
                    state.bodyFatHistory.take(15).forEach { sample ->
                        Text(
                            "${dateFormatter.format(sample.time)} · " +
                                String.format(Locale.FRANCE, "%.1f %%", sample.percent),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
