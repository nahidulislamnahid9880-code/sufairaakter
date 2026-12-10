package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.ConversationRepository
import com.example.data.local.SettingsRepository
import com.example.data.local.SufairaDatabase
import com.example.data.remote.AssistantApiClient

class SufairaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(application: Application) {
    private val database: SufairaDatabase by lazy {
        Room.databaseBuilder(
            application.applicationContext,
            SufairaDatabase::class.java,
            "sufaira_assistant_db",
        ).build()
    }

    val conversationRepository: ConversationRepository by lazy {
        ConversationRepository(database.conversationDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(application.applicationContext)
    }

    val assistantApiClient: AssistantApiClient by lazy {
        AssistantApiClient()
    }
}
