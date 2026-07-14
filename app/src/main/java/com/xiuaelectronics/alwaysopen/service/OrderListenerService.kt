package com.xiuaelectronics.alwaysopen.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.xiuaelectronics.alwaysopen.util.NotificationHelper
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.auth.FirebaseAuth

class OrderListenerService : Service() {
    private val db = FirebaseFirestore.getInstance()
    private var ordersListener: ListenerRegistration? = null
    private var chatsListener: ListenerRegistration? = null
    private lateinit var notificationHelper: NotificationHelper
    private var wakeLock: PowerManager.WakeLock? = null
    private var serviceStartTime = System.currentTimeMillis()

    override fun onCreate() {
        super.onCreate()
        notificationHelper = NotificationHelper(this)
        
        // Mantener el procesador despierto (Candado de energía)
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlwaysOpen:OrderListenerWakelock")
        wakeLock?.acquire()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        var userId = intent?.getStringExtra("USER_ID")
        var role = intent?.getStringExtra("ROLE")

        // Si el intent viene vacío (reinicio automático), intentamos recuperar el usuario
        if (userId == null) {
            userId = FirebaseAuth.getInstance().currentUser?.uid
        }

        if (userId != null) {
            startForegroundServiceNotification()
            
            Log.d("OrderListenerService", "Starting listener for user: $userId with role: $role")
            
            // Si el rol es desconocido, lo buscamos en Firestore
            if (role == null || role == "UNDEFINED") {
                db.collection("users").document(userId).get().addOnSuccessListener { doc ->
                    val detectedRole = doc.getString("role") ?: "CLIENT"
                    Log.d("OrderListenerService", "Role detected from Firestore: $detectedRole")
                    listenForNewContent(userId, detectedRole)
                }.addOnFailureListener {
                    Log.e("OrderListenerService", "Failed to detect role: ${it.message}")
                }
            } else {
                listenForNewContent(userId, role)
            }
        }

        // START_STICKY hace que Android intente revivir el servicio si lo mata
        return START_STICKY
    }

    private fun startForegroundServiceNotification() {
        val notification: Notification = NotificationCompat.Builder(this, NotificationHelper.SERVICE_CHANNEL_ID)
            .setContentTitle("AlwaysOpen está activo")
            .setContentText("Estamos atentos a tus nuevos pedidos y mensajes.")
            .setSmallIcon(com.xiuaelectronics.alwaysopen.R.drawable.alwaysopenlogo)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
    }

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

    // SI EL USUARIO CIERRA LA APP (SWIPE), EL SERVICIO SE REINICIA SOLO
    override fun onTaskRemoved(rootIntent: Intent?) {
        val restartServiceIntent = Intent(applicationContext, this.javaClass).apply {
            setPackage(packageName)
        }
        startService(restartServiceIntent)
        super.onTaskRemoved(rootIntent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ordersListener?.remove()
        chatsListener?.remove()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}

