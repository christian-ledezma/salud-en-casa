package bo.saludencasa

import android.app.Application
import bo.saludencasa.di.authModule
import bo.saludencasa.di.availabilityModule
import bo.saludencasa.di.catalogModule
import bo.saludencasa.di.conversationModule
import bo.saludencasa.di.coreModule
import bo.saludencasa.di.disputesModule
import bo.saludencasa.di.homeModule
import bo.saludencasa.di.locationModule
import bo.saludencasa.di.notificationsModule
import bo.saludencasa.di.profileModule
import bo.saludencasa.di.registryModule
import bo.saludencasa.di.requestsModule
import bo.saludencasa.di.reviewModule
import bo.saludencasa.di.searchModule
import bo.saludencasa.di.servicesModule
import bo.saludencasa.di.subscriptionModule
import bo.saludencasa.di.verificationModule
import bo.saludencasa.features.notifications.presentation.NotificationChannelSpec
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class SaludEnCasaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.ERROR else Level.NONE)
            androidContext(this@SaludEnCasaApplication)
            modules(
                coreModule,
                authModule,
                profileModule,
                locationModule,
                verificationModule,
                disputesModule,
                registryModule,
                subscriptionModule,
                catalogModule,
                searchModule,
                reviewModule,
                requestsModule,
                servicesModule,
                conversationModule,
                availabilityModule,
                notificationsModule,
                homeModule,
            )
        }
        NotificationChannelSpec.registerAll(this)
    }
}
