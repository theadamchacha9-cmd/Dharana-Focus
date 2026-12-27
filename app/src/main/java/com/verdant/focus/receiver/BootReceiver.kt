package com.verdant.focus.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.verdant.focus.VerdantApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val app = context.applicationContext as? VerdantApplication ?: return
            app.appScope.launch(Dispatchers.IO) {
                app.timerController.restoreState()
            }
        }
    }
}
