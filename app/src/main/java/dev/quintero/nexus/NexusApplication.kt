package dev.quintero.nexus

import android.app.Application
import android.content.Intent
import dev.quintero.nexus.feature.schedule.UniversityScheduleRepository
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class NexusApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installCrashDiagnostics()
        UniversityScheduleRepository.initialize(this)
    }

    private fun installCrashDiagnostics() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val traceText = "Thread: ${thread.name}\n\n$sw"
            val launched = runCatching {
                val intent = Intent(this, CrashReportActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(CrashReportActivity.EXTRA_TRACE, traceText)
                }
                startActivity(intent)
            }.isSuccess

            if (launched) {
                android.os.Process.killProcess(android.os.Process.myPid())
                exitProcess(10)
            } else {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
