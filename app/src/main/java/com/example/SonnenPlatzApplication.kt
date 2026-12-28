package com.example

import android.app.Application
import com.example.data.PlatformSubscriptionGatewayFactory
import com.example.data.PreferencesRepository
import com.example.data.SubscriptionGateway

class SonnenPlatzApplication : Application() {

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var subscriptionGateway: SubscriptionGateway
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        subscriptionGateway = PlatformSubscriptionGatewayFactory.create(this, preferencesRepository).also {
            it.initialize()
        }
    }
}
