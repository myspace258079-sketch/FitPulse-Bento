package com.fitpulse.bento

import android.app.Application
import androidx.work.Configuration
import com.fitpulse.bento.data.local.FitPulseDatabase
import com.fitpulse.bento.data.repository.FitPulseRepository
import com.fitpulse.bento.data.prefs.UserProfileStore

class FitPulseApplication : Application(), Configuration.Provider {
    val database by lazy { FitPulseDatabase.get(this) }
    val userProfileStore by lazy { UserProfileStore(this) }
    val repository by lazy { FitPulseRepository(this, database, userProfileStore) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()
}
