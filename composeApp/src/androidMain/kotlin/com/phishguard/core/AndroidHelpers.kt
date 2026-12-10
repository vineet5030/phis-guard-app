package com.phishguard.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.phishguard.MainActivity
import com.phishguard.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "10:42" for log entries. */
object AndroidClock {
    fun label(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Is this number saved in the phone's contacts? Returns false if we may not read contacts. */
object ContactLookup {
    fun isContact(context: Context, number: String): Boolean {
        if (number.isBlank() || !context.hasPermission(Manifest.permission.READ_CONTACTS)) return false
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { it.moveToFirst() } ?: false
        } catch (e: Exception) {
            false
        }
    }
}

/** Pop-up warnings in the notification shade. */
object Alerts {
    private const val CHANNEL_ID = "phishguard_alerts"
    private var nextId = 1000

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Scam alerts", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Warnings about scam calls, SMS, emails and links"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(nextId++, notification)
    }

    /** Standard warning for a verdict. Does nothing for safe items. */
    fun forVerdict(context: Context, verdict: Verdict, source: String) {
        if (verdict.tier == RiskTier.ALLOW) return
        val what = when (verdict.channel) {
            Channel.CALL -> "call"
            Channel.SMS -> "SMS"
            Channel.EMAIL -> "email"
            Channel.LINK -> "link"
        }
        val title = if (verdict.tier == RiskTier.BLOCK) "Scam $what blocked" else "Suspicious $what"
        val why = verdict.reasons.take(2).joinToString(" · ")
        show(context, "$title: $source", why)
    }
}
