package app.chef.cook

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ChefApp : Application() {
    lateinit var kitchen: Kitchen
        internal set

    lateinit var larder: Larder
        internal set

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        kitchen = Kitchen(this)
        larder = Larder(this, lazy { Vision(this) }, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
    }
}

val Context.kitchen: Kitchen get() = (applicationContext as ChefApp).kitchen
val Context.larder: Larder get() = (applicationContext as ChefApp).larder
