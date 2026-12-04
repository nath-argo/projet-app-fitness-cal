package com.nathargo.caloriefit

import android.app.Application
import com.nathargo.caloriefit.data.hc.HealthConnectManager

class CalorieFitApplication : Application() {

    lateinit var healthConnectManager: HealthConnectManager
        private set

    override fun onCreate() {
        super.onCreate()
        healthConnectManager = HealthConnectManager(this)
    }
}
