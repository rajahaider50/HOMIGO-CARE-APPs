package pk.homigocare.patient

import android.app.Application
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.utils.HomigoReminderWorker

class HomigoPatientApp : Application() {
    override fun onCreate() {
        super.onCreate()
        HomigoReminderWorker.ensureChannel(this)
        HomigoConsole.info("PatientApp", "HOMIGO CARE Patient initialized")

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            HomigoConsole.reportFatal(
                throwable = throwable,
                source = "Thread:${thread.name}",
                details = "Captured by HomigoPatientApp global handler",
            )
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
