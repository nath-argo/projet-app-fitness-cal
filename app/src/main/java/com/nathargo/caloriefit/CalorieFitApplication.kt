package com.nathargo.caloriefit

import android.app.Application
import com.nathargo.caloriefit.data.hc.HealthConnectManager
import com.nathargo.caloriefit.data.profile.ProfileStore
import com.nathargo.caloriefit.data.security.SecureStore

class CalorieFitApplication : Application() {

    lateinit var healthConnectManager: HealthConnectManager
        private set

    val profileStore: ProfileStore by lazy { ProfileStore(SecureStore(this)) }

    override fun onCreate() {
        super.onCreate()
        healthConnectManager = HealthConnectManager(this)
    }
}
