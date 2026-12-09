package network.flop.go.app

import android.app.Application
import network.flop.go.app.data.FlopRepository
import network.flop.go.app.work.SyncScheduler

/** Simple object graph (no DI framework). */
class AppGraph(application: Application) {
    val repository: FlopRepository = FlopRepository(application)
}

class FlopApplication : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        // idempotent unique-name scheduling
        SyncScheduler.scheduleAll(this)
    }
}
