package hapsari.ayudyadiah.sdnpojok2app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import hapsari.ayudyadiah.sdnpojok2app.admin.FragmentAbsensiGuru
import hapsari.ayudyadiah.sdnpojok2app.admin.FragmentAdminBeranda
import hapsari.ayudyadiah.sdnpojok2app.admin.FragmentDaftarUlangAdmin
import hapsari.ayudyadiah.sdnpojok2app.admin.FragmentPpdbAdmin
import hapsari.ayudyadiah.sdnpojok2app.admin.FragmentGuruAdmin
import hapsari.ayudyadiah.sdnpojok2app.databinding.ActivityMainBinding
import hapsari.ayudyadiah.sdnpojok2app.fragments.FragmentBeranda
import hapsari.ayudyadiah.sdnpojok2app.fragments.FragmentChatbot
import hapsari.ayudyadiah.sdnpojok2app.fragments.FragmentDaftarGuru
import hapsari.ayudyadiah.sdnpojok2app.fragments.FragmentDaftarUlang
import hapsari.ayudyadiah.sdnpojok2app.fragments.FragmentProfilSekolah

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Admin = akun Firebase non-anonim. Publik masuk anonim (Anonymous Auth).
        isAdmin = FirebaseAuth.getInstance().currentUser?.let { !it.isAnonymous } ?: false

        mintaIzinNotifikasi()
        simpanTokenFcm()
        setupBottomNav()

        if (savedInstanceState == null) bukaAwal(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        bukaAwal(intent)
    }

    private fun setupBottomNav() {
        b.bottomNav.menu.clear()
        b.bottomNav.inflateMenu(if (isAdmin) R.menu.bottom_nav_admin else R.menu.bottom_nav_public)
        b.bottomNav.setOnItemSelectedListener { item ->
            val fragment = fragmentUntuk(item.itemId)
            if (fragment != null) {
                openFragment(fragment)
                true
            } else {
                false
            }
        }
    }

    /** Pilih tab awal. Jika notifikasi diketuk, buka layar yang sesuai. */
    private fun bukaAwal(intent: Intent?) {
        val tujuan = intent?.getStringExtra(Constants.EXTRA_TUJUAN)
        val menuId = when {
            tujuan == Constants.TUJUAN_VERIFIKASI && isAdmin -> R.id.nav_verifikasi
            tujuan == Constants.TUJUAN_STATUS && !isAdmin -> R.id.nav_registrasi
            else -> b.bottomNav.menu.getItem(0).itemId
        }
        // Memicu listener di atas, sehingga fragment langsung terbuka
        b.bottomNav.selectedItemId = menuId
    }

    private fun fragmentUntuk(menuId: Int): Fragment? =
        if (isAdmin) {
            when (menuId) {
                R.id.nav_beranda -> FragmentAdminBeranda()
                R.id.nav_ppdb -> FragmentPpdbAdmin()
                R.id.nav_verifikasi -> FragmentDaftarUlangAdmin()
                R.id.nav_absensi -> FragmentAbsensiGuru()
                R.id.nav_guru -> FragmentGuruAdmin()
                else -> null
            }
        } else {
            when (menuId) {
                R.id.nav_beranda -> FragmentBeranda()
                R.id.nav_profil_sekolah -> FragmentProfilSekolah()
                R.id.nav_guru -> FragmentDaftarGuru()
                R.id.nav_registrasi -> FragmentDaftarUlang()
                R.id.nav_chatbot -> FragmentChatbot()
                else -> null
            }
        }

    /** Dipakai juga oleh fragment lain, misalnya Profil Admin atau Detail Verifikasi. */
    fun openFragment(fragment: Fragment, addToBackStack: Boolean = false) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(b.fragmentContainer.id, fragment)
        if (addToBackStack) transaction.addToBackStack(null)
        transaction.commit()
    }

    /** Pindah tab bawah dari fragment lain, misalnya dari Beranda ke Registrasi. */
    fun pilihTab(menuId: Int) {
        b.bottomNav.selectedItemId = menuId
    }

    private fun simpanTokenFcm() {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                Log.d("FCM_TOKEN", token)
                MyFirebaseMessagingService.simpanToken(this, token)
            }
            .addOnFailureListener { error ->
                Log.e("FCM_TOKEN", "Gagal mengambil token FCM", error)
            }
    }

    private fun mintaIzinNotifikasi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), Constants.REQ_NOTIF
            )
        }
    }
}
