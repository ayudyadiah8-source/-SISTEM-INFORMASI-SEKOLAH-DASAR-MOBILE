package hapsari.ayudyadiah.sdnpojok2app

object Constants {
    // Koleksi Firestore
    const val COLLECTION_USERS = "users"
    const val COLLECTION_PENDAFTARAN = "pendaftaran_siswa"

    // Status daftar ulang (harus sama dengan yang ditulis ke Firestore dan Laravel)
    const val STATUS_MENUNGGU = "Menunggu Verifikasi"
    const val STATUS_DITERIMA = "Diterima"
    const val STATUS_DITOLAK = "Ditolak"
    const val STATUS_BELUM = "Belum Daftar Ulang"

    // Notification channel
    const val CHANNEL_WALI = "ppdb_channel_id"
    const val CHANNEL_ADMIN = "verifikasi_channel_id"

    // Extra untuk membuka layar tertentu saat notifikasi diketuk
    const val EXTRA_TUJUAN = "tujuan"
    const val TUJUAN_STATUS = "status"
    const val TUJUAN_VERIFIKASI = "verifikasi"

    // SharedPreferences
    const val PREFS_FCM = "fcm_prefs"
    const val KEY_FCM_TOKEN = "fcm_token"

    const val REQ_NOTIF = 101
}