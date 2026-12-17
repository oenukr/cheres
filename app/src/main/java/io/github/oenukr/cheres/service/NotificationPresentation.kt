// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.oenukr.cheres.activity.AbstractTransactionActivity
import io.github.oenukr.cheres.model.TransactionInfo
import io.github.oenukr.cheres.recur.NotificationOptions
import io.github.oenukr.cheres.transaction.TransactionEntryRouter
import io.github.oenukr.cheres.utils.NotificationChannels

interface NotificationPresentation {
    fun generateNotification(
        context: Context,
        transactionInfo: TransactionInfo,
        tickerText: String,
        contentTitle: String,
        text: String,
    ): Notification {
        val notification: Notification = NotificationCompat.Builder(context, NotificationChannels.TRANSACTIONS)
            .setContentIntent(contentIntent(context, transactionInfo))
            .setSmallIcon(transactionInfo.notificationIcon)
            .setWhen(System.currentTimeMillis())
            .setTicker(tickerText)
            .setContentText(text)
            .setContentTitle(contentTitle)
            .setAutoCancel(true)
            .build()

        applyNotificationOptions(notification, transactionInfo.notificationOptions)

        return notification
    }

    /* https://stackoverflow.com/a/3730394/365675 */
    private fun contentIntent(context: Context, transactionInfo: TransactionInfo): PendingIntent {
        val intent = if (!transactionInfo.isTemplateLike) {
            TransactionEntryRouter.createEditIntent(context, transactionInfo.id)
        } else {
            Intent(context, transactionInfo.activity).apply {
                putExtra(AbstractTransactionActivity.TRAN_ID_EXTRA, transactionInfo.id)
                putExtra(TransactionEntryRouter.EXTRA_FORCE_LEGACY, true)
            }
        }
        return PendingIntent.getActivity(
            context,
            transactionInfo.id.toInt(),
            intent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun applyNotificationOptions(notification: Notification, notificationOptions: String?) {
        if (notificationOptions == null) {
            notification.defaults = Notification.DEFAULT_ALL
        } else {
            val options = NotificationOptions.parse(notificationOptions)
            options.apply(notification)
        }
    }
}
