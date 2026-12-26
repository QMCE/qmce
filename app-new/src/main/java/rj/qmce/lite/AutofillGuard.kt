package rj.qmce.lite

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.view.View
import rj.qmce.lite.util.QmceLog

/**
 * #16 guard (mitigation, not a root fix): the platform throws
 * `IllegalStateException: Autofill service could not be located.` from its autofill stack
 * (android.view.autofill) when the ROM's configured autofill service cannot be resolved — common
 * on Wear OS (no autofill service ships) and stripped/custom ROMs whose
 * Settings.Secure.AUTOFILL_SERVICE points at a removed package — as soon as a text field in a
 * window of our process starts an autofill session.
 *
 * Attribution of the crash's top frame: `xoa` is a name our R8 assigned to a bundled, already
 * obfuscated SDK class (release mapping: `a.a.a.a.d -> xoa`; the class ships in
 * app-new/libs/qq-sdk.jar / extracted-libs.jar / source.jar and is a blob parser with no
 * autofill or view code). It is neither first-party QMCE code nor androidx: the app's own
 * Kotlin/Java sources contain no autofill usage (git grep on origin/main only matches inside
 * bundled .so binaries). The throwing framework code is not patchable from this repo, and the
 * crashing windows belong to the in-process QQ Watch runtime (9.0.7 baseline), so this guard is
 * a process-level mitigation only.
 *
 * Mechanism: every activity window created in this process is opted out of autofill by marking
 * its decor view IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS at create/start; the framework
 * skips session start for non-autofillable hierarchies, which keeps it off the throwing path.
 * Needs device verification. QQ text fields lose autofill suggestions (Wear ships none anyway).
 * Dialog/popup windows are not covered by activity lifecycle callbacks. Touches no QQ kernel
 * classes or ProGuard keeps.
 */
object AutofillGuard {
    private const val TAG = "AutofillGuard"

    fun install(app: Application) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                optOut(activity)
            }

            override fun onActivityStarted(activity: Activity) {
                // Re-assert in case the activity replaced its window decor after create.
                optOut(activity)
            }

            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        QmceLog.d(TAG, "installed autofill opt-out for process windows")
    }

    private fun optOut(activity: Activity) {
        runCatching {
            activity.window.decorView.importantForAutofill =
                View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }.onFailure {
            QmceLog.w(TAG, "autofill opt-out failed for ${activity.javaClass.name}", it)
        }
    }
}
