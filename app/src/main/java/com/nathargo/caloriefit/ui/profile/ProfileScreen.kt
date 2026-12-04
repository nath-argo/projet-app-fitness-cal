package com.nathargo.caloriefit.ui.profile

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
fun ProfileScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Profil, BMR (Katch-McArdle / Mifflin-St Jeor) et toggles d'écriture Health Connect : " +
                "livrables 2–3.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
