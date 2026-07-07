package com.example.alwaysopen.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.alwaysopen.util.NotificationHelper
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class OrderListenerService : Service() {
    private val db = FirebaseFirestore.getInstance()
    private var ordersListener: ListenerRegistration? = null
    private var chatsListener: ListenerRegistration? = null
    private lateinit var notificationHelper: NotificationHelper

    override fun onCreate() {
        super.onCreate()
        notificationHelper = NotificationHelper(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val userId = intent?.getStringExtra("USER_ID")
        val role = intent?.getStringExtra("ROLE")

        if (userId != null) {
            startForegroundServiceNotification()
            listenForNewContent(userId, role ?: "CLIENT")
        }

        return START_STICKY
    }

    private fun startForegroundServiceNotification() {
        val notification: Notification = NotificationCompat.Builder(this, NotificationHelper.SERVICE_CHANNEL_ID)
            .setContentTitle("AlwaysOpen está activo")
            .setContentText("Estamos atentos a tus nuevos pedidos y mensajes.")
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(1, notification)
    }

    private var serviceStartTime = System.currentTimeMillis()

    private fun listenForNewContent(userId: String, role: String) {
        serviceStartTime = System.currentTimeMillis()
        // 1. Listen for new orders (Only for Sellers)
        if (role == "SELLER") {
            ordersListener?.remove()
            ordersListener = db.collection("orders")
                .whereEqualTo("storeId", userId)
                .whereEqualTo("status", "PENDING")
                .addSnapshotListener { snapshot, e ->
                    if (e != null) return@addSnapshotListener
                    snapshot?.documentChanges?.forEach { dc ->
                        if (dc.type == DocumentChange.Type.ADDED) {
                            val createdAtTs = dc.document.getTimestamp("createdAt")
                            val createdAtMillis = createdAtTs?.toDate()?.time ?: 0L
                            
                            // Solo notificar si se creó después de iniciar el servicio
                            if (createdAtMillis > serviceStartTime - 5000) {
                                val clientName = dc.document.getString("clientName") ?: "un cliente"
                                notificationHelper.showOrderNotification(
                                    "¡Nuevo Pedido! 🛍️",
                                    "$clientName ha realizado un pedido en tu tienda."
                                )
                            }
                        }
                    }
                }
        }

        // 2. Listen for new messages (For everyone)
        chatsListener?.remove()
        chatsListener = db.collection("chats")
            .whereArrayContains("participants", userId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                snapshot?.documentChanges?.forEach { dc ->
                    if (dc.type == DocumentChange.Type.ADDED) {
                        val senderId = dc.document.getString("senderId")
                        val text = dc.document.getString("text") ?: "Nuevo mensaje"
                        val timestamp = dc.document.getTimestamp("timestamp")?.toDate()?.time ?: 0L
                        
                        // Solo notificar si yo soy el receptor y es un mensaje nuevo
                        if (senderId != userId && timestamp > serviceStartTime - 5000) {
                            notificationHelper.showOrderNotification(
                                "Nuevo mensaje 💬",
                                text
                            )
                        }
                    }
                }
            }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ordersListener?.remove()
        chatsListener?.remove()
        super.onDestroy()
    }
}
