package com.fitpulse.bento

import android.app.Application
import androidx.work.Configuration
import com.fitpulse.bento.data.local.FitPulseDatabase
import com.fitpulse.bento.data.repository.FitPulseRepository

class FitPulseApplication : Application(), Configuration.Provider {
    val database by lazy { FitPulseDatabase.get(this) }
    val repository by lazy { FitPulseRepository(this, database) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()
}
