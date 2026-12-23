package io.github.sajeyks.greencost.feature.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * One SMS prompt for READ_SMS (the history) and RECEIVE_SMS (new messages as they arrive).
 * They share Android's SMS group, so the user sees a single question. Detects "Don't ask again".
 */
@Stable
class SmsPermissionState internal constructor(
    private val context: Context,
    private val launch: () -> Unit,
    blockedState: () -> Boolean,
) {
    private val blocked = blockedState

    /** True once Android will no longer show the prompt; only app settings can grant it. */
    val isBlocked: Boolean get() = blocked()

    val isGranted: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun request() = launch()

    fun openAppSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/**
 * @param onResult called after each prompt with whether access was granted.
 * Also calls [onResult] with true when the user comes back from app settings having allowed it.
 */
@Composable
fun rememberSmsPermission(onResult: (granted: Boolean) -> Unit): SmsPermissionState {
    val context = LocalContext.current
    var blocked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        // Reading the history is what matters; live pickup is a bonus the user can still refuse.
        val granted = result[Manifest.permission.READ_SMS] == true
        if (!granted) {
            val activity = context.findActivity()
            // After a refusal, no rationale means Android has stopped showing the prompt.
            blocked = activity != null && !activity.shouldShowRequestPermissionRationale(Manifest.permission.READ_SMS)
        }
        onResult(granted)
    }
    val state = SmsPermissionState(context, { launcher.launch(SMS_PERMISSIONS) }, { blocked })
    LifecycleResumeEffect(Unit) {
        if (state.isGranted) onResult(true)
        onPauseOrDispose { }
    }
    return state
}

private val SMS_PERMISSIONS = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
