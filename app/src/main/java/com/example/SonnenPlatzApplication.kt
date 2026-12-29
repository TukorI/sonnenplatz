package com.example

import android.app.Application
import com.example.data.PreferencesRepository

class SonnenPlatzApplication : Application() {

    lateinit var preferencesRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
    }
}
