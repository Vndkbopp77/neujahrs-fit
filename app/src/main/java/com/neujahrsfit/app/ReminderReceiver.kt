package com.neujahrsfit.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderScheduler.showNotification(
            context,
            "Zeit für dein Neujahrs-Fit Training!",
            "Turnschuhe anziehen und los – schon 15 Minuten stärken Rücken & Ausdauer."
        )
        ReminderScheduler.reschedule(context)
    }
}
