package com.xiuaelectronics.alwaysopen.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.google.firebase.auth.FirebaseAuth

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null) {
                Log.d("BootReceiver", "Re-starting notification service after boot for user: ${user.uid}")
                val serviceIntent = Intent(context, OrderListenerService::class.java).apply {
                    putExtra("USER_ID", user.uid)
                    // El rol se actualizará una vez el servicio inicie y consulte Firestore
                    putExtra("ROLE", "UNDEFINED") 
                }
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }
        }
    }
}

