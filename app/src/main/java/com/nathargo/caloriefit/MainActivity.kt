package com.nathargo.caloriefit

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = dynamicScheme()) {
                MainScreen()
            }
        }
    }
}

@Composable
private fun dynamicScheme() = if (Build.VERSION.SDK_INT >= 31) {
    if (isSystemInDarkTheme()) dynamicDarkColorScheme(LocalContext.current)
    else dynamicLightColorScheme(LocalContext.current)
} else {
    if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
}

suspend fun loadMetrics(context: Context): Pair<TodayMetrics?, Boolean> {
    if (!Hc.isAvailable(context)) return null to false
    return withContext(Dispatchers.IO) {
        try {
            val granted = Hc.hasReadPermissions(Hc.grantedPermissions(context))
            if (!granted) null to false
            else Hc.readToday(context) to true
        } catch (e: Exception) {
            null to false
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ProfileStore(context) }
    var profile by remember { mutableStateOf(store.load()) }
    var metrics by remember { mutableStateOf<TodayMetrics?>(null) }
    var granted by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        profile = store.load().let(transform).also { store.save(it) }
    }

    fun refresh() {
        scope.launch {
            refreshing = true
            val (m, g) = loadMetrics(context)
            metrics = m
            granted = g
            refreshing = false
            MetricsWidgetProvider.updateAll(context)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { newGranted ->
        granted = Hc.hasReadPermissions(newGranted)
        if (granted) refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Aujourd'hui", style = MaterialTheme.typography.headlineSmall)
        val m = metrics
        if (m != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicatorCard("Pas", formatInt(m.steps), Modifier.weight(1f))
                IndicatorCard(
                    "Distance",
                    String.format(Locale.FRANCE, "%.2f km", m.distanceMeters / 1000.0),
                    Modifier.weight(1f),
                )
            }
            val bmrToday = Bmr.kcalPerDay(profile)?.first?.let { it * fractionOfDay() } ?: 0.0
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        String.format(Locale.FRANCE, "%.0f kcal", m.activeKcal + bmrToday),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        "Calories totales du jour",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Activité : " + String.format(Locale.FRANCE, "%.0f kcal", m.activeKcal) +
                            "  ·  Métabolisme de base : " +
                            String.format(Locale.FRANCE, "%.0f kcal", bmrToday),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Text(
                if (refreshing) "Lecture en cours…"
                else "Aucune donnée — accordez les permissions Health Connect puis actualisez.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (!granted) {
            Text(
                "Permissions Health Connect incomplètes.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { scope.launch { permissionLauncher.launch(Hc.readPermissions) } }) {
                Text("Accorder les permissions")
            }
            Button(onClick = { refresh() }) { Text("Actualiser") }
        }

        Text("Données corporelles", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = profile.sex == "H",
                onClick = { updateProfile { it.copy(sex = "H") } },
                label = { Text("Homme") },
            )
            FilterChip(
                selected = profile.sex == "F",
                onClick = { updateProfile { it.copy(sex = "F") } },
                label = { Text("Femme") },
            )
        }
        OutlinedTextField(
            value = if (profile.birthYear == 0) "" else profile.birthYear.toString(),
            onValueChange = { text ->
                val year = text.filter { it.isDigit() }.take(4).toIntOrNull() ?: 0
                updateProfile { it.copy(birthYear = year) }
            },
            label = { Text("Année de naissance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        profile.age?.let {
            Text(
                "Âge : $it ans",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = formatDecimal(profile.heightCm),
                onValueChange = { text ->
                    updateProfile { it.copy(heightCm = text.replace(',', '.').toFloatOrNull() ?: 0f) }
                },
                label = { Text("Taille (cm)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = formatDecimal(profile.weightKg),
                onValueChange = { text ->
                    updateProfile { it.copy(weightKg = text.replace(',', '.').toFloatOrNull() ?: 0f) }
                },
                label = { Text("Poids (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = formatDecimal(profile.bodyFatPercent),
            onValueChange = { text ->
                updateProfile { it.copy(bodyFatPercent = text.replace(',', '.').toFloatOrNull() ?: 0f) }
            },
            label = { Text("% masse grasse (optionnel)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Bmr.kcalPerDay(profile)?.let { (kcal, method) ->
            Text(
                "Métabolisme de base : ${String.format(Locale.FRANCE, "%.0f", kcal)} kcal/jour ($method)",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun IndicatorCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun fractionOfDay(): Double {
    val now = LocalTime.now()
    return (now.hour * 60 + now.minute) / 1440.0
}

private fun formatDecimal(value: Float): String =
    if (value == 0f) "" else value.toString()

private fun formatInt(value: Long): String =
    String.format(Locale.FRANCE, "%,d", value).replace('\u00a0', ' ')
