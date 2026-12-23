package io.github.sajeyks.greencost.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sajeyks.greencost.core.model.AppLink
import javax.inject.Inject
import javax.inject.Singleton

/** The app's notification channels. */
enum class Channel(val id: String, val title: String, val description: String) {
    RECAP("recap", "Monthly recap", "Last month's M-Pesa fees, on the 1st"),
    WRAPPED("wrapped", "Wrapped", "When your year's Wrapped is ready"),
    UPDATES("updates", "App updates", "When a new version of GreenCost is out"),
}

/** Posts every GreenCost notification. One place for channels, icon, colour and tap target. */
@Singleton
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {

    val canPost: Boolean
        get() = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        Channel.entries.forEach {
            manager.createNotificationChannel(
                NotificationChannel(it.id, it.title, NotificationManager.IMPORTANCE_DEFAULT).apply { description = it.description },
            )
        }
    }

    fun post(channel: Channel, id: Int, title: String, text: String, link: AppLink) {
        if (!canPost) return
        ensureChannels()
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            putExtra(AppLink.EXTRA, link.encode())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } ?: return
        val tap = PendingIntent.getActivity(context, id, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_stat_greencost)
            .setColor(0xFF2CB34A.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // checked by canPost
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    companion object {
        const val ID_RECAP = 1
        const val ID_WRAPPED = 2
        const val ID_UPDATE = 3
    }
}
