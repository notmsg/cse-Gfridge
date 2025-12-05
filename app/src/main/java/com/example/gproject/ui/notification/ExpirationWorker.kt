package com.example.gproject.ui.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.gproject.R
import com.example.gproject.data.Ingredient
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Date
import java.util.concurrent.TimeUnit

class ExpirationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            checkIngredientsAndNotify()
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private suspend fun checkIngredientsAndNotify() {
        val db = Firebase.firestore
        val fridgeId = "fridge_id"


        val snapshot = db.collection("fridges").document(fridgeId)
            .collection("ingredients").get().await()

        val ingredients = snapshot.toObjects(Ingredient::class.java)
        val today = Calendar.getInstance()

        ingredients.forEach { ingredient ->
            val expiration = ingredient.expiration_date ?: return@forEach

            val diff = getDaysDifference(today.time, expiration)

            if (diff == 0L || diff == 1L) {
                val title = "유통기한 임박 🚨"
                val message = if (diff == 0L) {
                    "${ingredient.name}의 유통기한이 오늘까지입니다!"
                } else {
                    "${ingredient.name}의 유통기한이 하루 남았습니다."
                }

                sendSystemNotification(title, message)

                saveNotificationToFirestore(db, fridgeId, title, message)            }
        }
    }

    private fun sendSystemNotification(title: String, message: String) {
        val channelId = "expiration_channel"
        val context = applicationContext

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "유통기한 알림",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
    }

    private suspend fun saveNotificationToFirestore(
        db: com.google.firebase.firestore.FirebaseFirestore,
        fridgeId: String,
        title: String,
        message: String
    ) {
        val notificationData = hashMapOf(
            "title" to title,
            "message" to message,
            "timestamp" to Date(),
            "isRead" to false,
            "type" to "EXPIRATION"
        )

        db.collection("fridges").document(fridgeId)
            .collection("notifications").add(notificationData).await()
    }

    private fun getDaysDifference(today: Date, expiration: Date): Long {
        val diffInMillis = expiration.time - today.time
        return TimeUnit.MILLISECONDS.toDays(diffInMillis)
    }
}