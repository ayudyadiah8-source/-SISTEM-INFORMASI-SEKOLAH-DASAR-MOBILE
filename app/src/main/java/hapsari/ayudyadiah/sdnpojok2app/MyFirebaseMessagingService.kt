package hapsari.ayudyadiah.sdnpojok2app

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        simpanToken(this, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        // Server sebaiknya mengirim isi umum, misalnya "Status pendaftaran Anda berubah".
        // Nama siswa dan NISN tidak dikirim lewat notifikasi.
        val title = message.notification?.title ?: message.data["title"] ?: "SDN Pojok 2"
        val body = message.notification?.body ?: message.data["body"] ?: return
        val untukAdmin = message.data["target"] == "admin"

        tampilkanNotifikasi(title, body, untukAdmin)
    }

    @SuppressLint("MissingPermission")
    private fun tampilkanNotifikasi(title: String, body: String, untukAdmin: Boolean) {
        if (!bolehTampilkan()) return

        val channelId = if (untukAdmin) Constants.CHANNEL_ADMIN else Constants.CHANNEL_WALI
        val tujuan = if (untukAdmin) Constants.TUJUAN_VERIFIKASI else Constants.TUJUAN_STATUS

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(Constants.EXTRA_TUJUAN, tujuan)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(this)
            .notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun bolehTampilkan(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    companion object {
        /**
         * Simpan token ke perangkat. Jika admin sedang login, token juga disimpan di Firestore
         * (users/{uid}) agar admin menerima notifikasi pengajuan masuk.
         * Token wali disimpan di data pendaftaran saat formulir dikirim.
         */
        fun simpanToken(context: Context, token: String) {
            context.getSharedPreferences(Constants.PREFS_FCM, Context.MODE_PRIVATE)
                .edit()
                .putString(Constants.KEY_FCM_TOKEN, token)
                .apply()

            val user = FirebaseAuth.getInstance().currentUser ?: return
            if (user.isAnonymous) return

            FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_USERS)
                .document(user.uid)
                .set(
                    mapOf("fcmToken" to token, "email" to user.email),
                    SetOptions.merge()
                )
        }
    }
}