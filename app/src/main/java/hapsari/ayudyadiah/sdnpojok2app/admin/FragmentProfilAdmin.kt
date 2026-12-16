package hapsari.ayudyadiah.sdnpojok2app.admin

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import hapsari.ayudyadiah.sdnpojok2app.BuildConfig
import hapsari.ayudyadiah.sdnpojok2app.Constants
import hapsari.ayudyadiah.sdnpojok2app.MainActivity
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentProfilAdminBinding
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemSettingRowBinding
import hapsari.ayudyadiah.sdnpojok2app.network.toast

class FragmentProfilAdmin : Fragment() {

    private var _b: FragmentProfilAdminBinding? = null
    private val b get() = _b!!

    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentProfilAdminBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiAdmin(this, "Profil Admin", "Pengaturan akun")

        val email = auth.currentUser?.email.orEmpty()
        val nama = email.substringBefore("@").ifEmpty { "admin" }
        b.tvEmailAdmin.text = email.ifEmpty { "-" }
        b.tvSelamatDatangAdmin.text = "Selamat datang, $nama"
        b.tvAvatarInisial.text = inisial(nama)

        aturBaris(b.rowSandi, R.drawable.ic_lock, "Ubah kata sandi", "Perbarui kata sandi akun") {
            ubahSandi()
        }
        aturBaris(b.rowTentang, R.drawable.ic_info, "Tentang aplikasi", "Versi ${BuildConfig.VERSION_NAME}") {
            tampilTentang()
        }

        b.rowNotifikasi.ivIcon.setImageResource(R.drawable.ic_notifications)
        b.rowNotifikasi.tvJudulRow.text = "Notifikasi pengajuan"
        b.rowNotifikasi.tvSubRow.text = "Terima notifikasi saat ada pengajuan baru"
        b.rowNotifikasi.ivChevron.visibility = View.GONE
        b.rowNotifikasi.switchRow.visibility = View.VISIBLE
        muatStatusNotif()

        b.btnKeluarAdmin.setOnClickListener { keluar() }
    }

    private fun aturBaris(
        row: ItemSettingRowBinding,
        icon: Int,
        judul: String,
        sub: String,
        onKlik: () -> Unit
    ) {
        row.ivIcon.setImageResource(icon)
        row.tvJudulRow.text = judul
        row.tvSubRow.text = sub
        row.switchRow.visibility = View.GONE
        row.root.setOnClickListener { onKlik() }
    }

    /** Status notifikasi disimpan di users/{uid}. Laravel memeriksa field ini sebelum mengirim FCM. */
    private fun muatStatusNotif() {
        val uid = auth.currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection(Constants.COLLECTION_USERS)
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val sw = _b?.rowNotifikasi?.switchRow ?: return@addOnSuccessListener
                sw.isChecked = doc.getBoolean("notif_aktif") ?: true
                // Listener dipasang setelah nilai awal diset, agar tidak memicu simpan otomatis
                sw.setOnCheckedChangeListener { _, on -> simpanNotif(on) }
            }
    }

    private fun simpanNotif(on: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection(Constants.COLLECTION_USERS)
            .document(uid)
            .set(mapOf("notif_aktif" to on), SetOptions.merge())
            .addOnSuccessListener {
                toast(if (on) "Notifikasi diaktifkan" else "Notifikasi dinonaktifkan")
            }
            .addOnFailureListener { toast("Gagal menyimpan pengaturan") }
    }

    private fun ubahSandi() {
        val user = auth.currentUser ?: return
        val input = EditText(requireContext()).apply {
            hint = "Kata sandi baru (min. 6 karakter)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(48, 32, 48, 32)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Ubah kata sandi")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val pw = input.text.toString()
                if (pw.length < 6) {
                    toast("Kata sandi minimal 6 karakter")
                    return@setPositiveButton
                }
                user.updatePassword(pw).addOnCompleteListener { task ->
                    when {
                        task.isSuccessful -> toast("Kata sandi diperbarui")
                        task.exception is FirebaseAuthRecentLoginRequiredException ->
                            toast("Keluar lalu masuk kembali, kemudian ulangi")
                        else -> toast("Gagal: ${task.exception?.localizedMessage}")
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun tampilTentang() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("SDN Pojok 2")
            .setMessage("Aplikasi pendaftaran dan informasi sekolah.\nVersi ${BuildConfig.VERSION_NAME}")
            .setPositiveButton("Tutup", null)
            .show()
    }

    /** Keluar dari akun admin lalu kembali sebagai publik (anonim). */
    private fun keluar() {
        val ctx = requireContext()
        auth.signOut()
        auth.signInAnonymously().addOnCompleteListener {
            val intent = Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            ctx.startActivity(intent)
        }
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}