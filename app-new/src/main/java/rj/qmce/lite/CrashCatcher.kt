package rj.qmce.lite

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import com.microsoft.appcenter.crashes.Crashes
import rj.qmce.lite.util.QmceLog
import rj.qmce.lite.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

data class CrashReport(
    val id: String,
    val process: String,
    val thread: String,
    val error: String,
    val stacktrace: String,
)

object CrashCatcher {

    const val PREFS_NAME = "qmce_crash_report"
    private const val KEY_ID = "id"
    private const val KEY_PROCESS = "process"
    private const val KEY_THREAD = "thread"
    private const val KEY_ERROR = "error"
    private const val KEY_STACKTRACE = "stacktrace"
    private const val TAG = "CrashCatcher"

    private val installed = AtomicBoolean(false)
    private val handlingCrash = AtomicBoolean(false)
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            handleUncaughtException(context, thread, throwable)
        }
        QmceLog.d(TAG, "installed process=${currentProcessName(context)}")
    }

    fun readLatestReport(context: Context, intent: Intent? = null): CrashReport {
        val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        fun value(key: String, fallback: String): String {
            return intent?.getStringExtra(key)
                ?: preferences.getString(key, null)
                ?: fallback
        }
        return CrashReport(
            id = value(KEY_ID, "UNKNOWN"),
            process = value(KEY_PROCESS, "[Unknown]"),
            thread = value(KEY_THREAD, "unknown"),
            error = value(KEY_ERROR, "未知错误"),
            stacktrace = value(KEY_STACKTRACE, "暂无堆栈信息"),
        )
    }

    private fun handleUncaughtException(context: Context, thread: Thread, throwable: Throwable) {
        if (!handlingCrash.compareAndSet(false, true)) {
            QmceLog.e(TAG, "CrashActivity itself crashed; terminating process", throwable)
            previousHandler?.uncaughtException(thread, throwable)
                ?: terminateProcess()
            return
        }

        val benign = isBenignKernelSendRace(throwable)
        val report = CrashReport(
            id = createReportId(),
            process = processTag(context),
            thread = thread.name.ifBlank { "unknown" },
            error = "${throwable.javaClass.name}: ${throwable.message ?: "无错误消息"}",
            stacktrace = Log.getStackTraceString(throwable),
        )
        QmceLog.e(
            TAG,
            "${report.process} ${report.thread} report=${report.id}: ${report.error}",
            throwable
        )
        persistReport(context, report)
        reportToAppCenter(context, report, throwable, fatal = !benign)

        if (benign) {
            // qq-sdk.jar internals (KernelSendObserver.onReceive) call
            // MobileQQ.sMobileQQ.peekAppRuntime().getCurrentUin() without a null
            // check, and the SDK itself attaches that observer to every kernel
            // send via NewIntent.setObserver. After logout nulls the runtime, a
            // late send result dispatches into it and NPEs on a Job pool thread
            // (issue #29). We do not register or proxy that observer, so the
            // only source-level hook is this handler: log, report, drop the
            // result, and let the pool thread die without a crash UI. The
            // executor respawns it; login/send state is unaffected.
            QmceLog.w(TAG, "suppressed benign KernelSendObserver send-race NPE report=${report.id}")
            handlingCrash.set(false)
            return
        }

        val intent = Intent(context, rj.qmce.lite.ui.CrashActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra(KEY_ID, report.id)
            putExtra(KEY_PROCESS, report.process)
            putExtra(KEY_THREAD, report.thread)
            putExtra(KEY_ERROR, report.error)
            putExtra(KEY_STACKTRACE, report.stacktrace)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { QmceLog.e(TAG, "Unable to open CrashActivity", it) }
    }

    private fun persistReport(context: Context, report: CrashReport) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ID, report.id)
            .putString(KEY_PROCESS, report.process)
            .putString(KEY_THREAD, report.thread)
            .putString(KEY_ERROR, report.error)
            .putString(KEY_STACKTRACE, report.stacktrace)
            .putLong("timestamp", System.currentTimeMillis())
            .commit()
    }

    /**
     * Matches the exact qq-sdk send-race from issue #29: NPE invoking
     * mqq.app.AppRuntime.getCurrentUin() thrown inside
     * com.tencent.qqnt.kernel.msf.KernelSendObserver.onReceive. Deliberately
     * narrow — any other NPE keeps the normal crash flow.
     */
    private fun isBenignKernelSendRace(throwable: Throwable): Boolean {
        if (throwable !is NullPointerException) return false
        val message = throwable.message.orEmpty()
        if (!message.contains("mqq.app.AppRuntime.getCurrentUin")) return false
        return throwable.stackTrace.any { frame ->
            frame.className == "com.tencent.qqnt.kernel.msf.KernelSendObserver" &&
                frame.methodName == "onReceive"
        }
    }

    private fun reportToAppCenter(
        context: Context,
        report: CrashReport,
        throwable: Throwable,
        fatal: Boolean = true,
    ) {
        if (!SettingsViewModel.isAppCenterReportingEnabled(context)) {
            QmceLog.w(TAG, "App Center disabled; skip trackError report=${report.id}")
            return
        }
        runCatching {
            Crashes.trackError(
                throwable,
                mapOf(
                    "qmce_report_id" to report.id,
                    "qmce_process" to report.process,
                    "qmce_thread" to report.thread,
                    "qmce_fatal" to fatal.toString(),
                ),
                emptyList(),
            )
        }.onFailure {
            QmceLog.w(TAG, "App Center Crashes unavailable; local report is still saved", it)
        }
    }

    private fun createReportId(): String {
        val date = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val suffix = UUID.randomUUID().toString().replace("-", "").take(8).uppercase(Locale.US)
        return "QMCE-$date-$suffix"
    }

    private fun processTag(context: Context): String {
        val name = currentProcessName(context)
        return if (name.endsWith(":MSF", ignoreCase = true)) "[MSF]" else "[Main]"
    }

    private fun currentProcessName(context: Context): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            context.packageName
        }
    }

    private fun terminateProcess(): Nothing {
        Process.killProcess(Process.myPid())
        exitProcess(10)
    }
}
