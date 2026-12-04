package com.nathargo.caloriefit.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TodayScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Aujourd'hui", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Tuiles Calories / Distance / Pas et navigation par période : livrable 5 " +
                "(écrans simples : livrables 2–4, CDC D9).",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
