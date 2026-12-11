package pk.homigocare.professional

import android.app.Application
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.utils.HomigoReminderWorker

class HomigoProApp : Application() {
    override fun onCreate() {
        super.onCreate()
        HomigoReminderWorker.ensureChannel(this)
        HomigoConsole.info("ProApp", "HOMIGO CARE Pro initialized")

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            HomigoConsole.reportFatal(
                throwable = throwable,
                source = "Thread:${thread.name}",
                details = "Captured by HomigoProApp global handler",
            )
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
