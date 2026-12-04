package com.nathargo.caloriefit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.ui.CalorieFitRoot
import com.nathargo.caloriefit.ui.theme.CalorieFitTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager: HealthConnectManager = (application as CalorieFitApplication).healthConnectManager
        setContent {
            CalorieFitTheme {
                CalorieFitRoot(manager)
            }
        }
    }
}
