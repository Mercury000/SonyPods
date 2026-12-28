package dev.sonypods

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * Runtime override of the manifest's `enableOnBackInvokedCallback` opt-in.
 *
 * The platform only exposes the switch through the hidden
 * `ApplicationInfo.setEnableOnBackInvokedCallback`, so the same hidden-API bypass the
 * Miuix example uses is applied here. Activities created after [apply] pick the value
 * up; callers that flip it while an activity is alive must recreate it.
 */
object PredictiveBack {
    private const val EXEMPTION =
        "Landroid/content/pm/ApplicationInfo;->setEnableOnBackInvokedCallback"

    fun apply(context: Context, enabled: Boolean) = apply(context.applicationInfo, enabled)

    @SuppressLint("PrivateApi")
    fun apply(applicationInfo: ApplicationInfo, enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        try {
            HiddenApiBypass.addHiddenApiExemptions(EXEMPTION)
            val method = ApplicationInfo::class.java.getDeclaredMethod(
                "setEnableOnBackInvokedCallback",
                Boolean::class.javaPrimitiveType,
            )
            method.isAccessible = true
            method.invoke(applicationInfo, enabled)
        } catch (_: ReflectiveOperationException) {
            // Keep the platform default when the hidden method is unavailable.
        } catch (_: SecurityException) {
            // The platform restricts access to this hidden API.
        }
    }
}
