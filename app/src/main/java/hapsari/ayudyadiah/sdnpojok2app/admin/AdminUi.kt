package hapsari.ayudyadiah.sdnpojok2app.admin

import android.graphics.BitmapFactory
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.Response
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import hapsari.ayudyadiah.sdnpojok2app.Constants
import hapsari.ayudyadiah.sdnpojok2app.CryptoAes
import hapsari.ayudyadiah.sdnpojok2app.MainActivity
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.LayoutTopBarBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.VolleyMultipartRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Request ke Laravel dengan ID token Firebase di header Authorization. */
object AdminApi {
    fun multipart(
        fragment: Fragment,
        path: String,
        params: Map<String, String>,
        photo: VolleyMultipartRequest.DataPart? = null,
        onOk: (JSONObject) -> Unit,
        onErr: (String) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null || user.isAnonymous) {
            onErr("Sesi admin berakhir, silakan login ulang")
            return
        }
        user.getIdToken(false)
            .addOnSuccessListener { result ->
                val token = result.token.orEmpty()
                val req = object : VolleyMultipartRequest(
                    Request.Method.POST,
                    Api.url(path),
                    Response.ErrorListener { onErr(Api.pesanError(it)) },
                    Response.Listener { response ->
                        val json = runCatching { JSONObject(String(response.data, Charsets.UTF_8)) }.getOrNull()
                        if (json != null) onOk(json) else onErr("Format data tidak valid")
                    }
                ) {
                    override fun getParams(): Map<String, String> = params

                    override fun getByteData(): Map<String, VolleyMultipartRequest.DataPart> =
                        if (photo == null) emptyMap() else mapOf("foto" to photo)

                    override fun getHeaders(): MutableMap<String, String> = hashMapOf(
                        "Authorization" to "Bearer $token",
                        "Accept" to "application/json"
                    )
                }
                req.tag = fragment
                Api.add(fragment.requireContext(), req)
            }
            .addOnFailureListener { onErr("Gagal memeriksa sesi: ${it.message}") }
    }

    fun request(
        fragment: Fragment,
        method: Int,
        path: String,
        params: Map<String, String>? = null,
        onOk: (JSONObject) -> Unit,
        onErr: (String) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null || user.isAnonymous) {
            onErr("Sesi admin berakhir, silakan login ulang")
            return
        }
        // getIdToken(false) memakai token yang masih berlaku, dan memperbarui otomatis jika kedaluwarsa
        user.getIdToken(false)
            .addOnSuccessListener { result ->
                val token = result.token.orEmpty()
                val req = object : StringRequest(
                    method, Api.url(path),
                    { body ->
                        val json = try { JSONObject(body) } catch (e: Exception) { null }
                        if (json != null) onOk(json) else onErr("Format data tidak valid")
                    },
                    { onErr(Api.pesanError(it)) }
                ) {
                    override fun getParams(): MutableMap<String, String> =
                        (params ?: emptyMap()).toMutableMap()

                    override fun getHeaders(): MutableMap<String, String> = hashMapOf(
                        "Authorization" to "Bearer $token",
                        "Accept" to "application/json"
                    )
                }
                req.tag = fragment
                Api.add(fragment.requireContext(), req)
            }
            .addOnFailureListener { onErr("Gagal memeriksa sesi: ${it.message}") }
    }
}

data class DaftarUlangItem(
    val id: String,
    val nama: String,
    val nisn: String,
    val kelas: String,
    val asal: String,
    val jk: String,
    val tglLahir: String,
    val wali: String,
    val waNo: String,
    val status: String,
    val fileAkta: String,
    val fileKk: String,
    val catatan: String,
    val dibuatMs: Long
)

data class PpdbItem(
    val id: String,
    val nama: String,
    val nik: String,
    val nisn: String,
    val noDaftar: String,
    val jk: String,
    val periode: String
)

data class GuruAdminItem(
    val id: String,
    val nama: String,
    val nip: String,
    val bagian: String,
    val lulusan: String,
    val kompetensi: String,
    val foto: String
)

/** Dekripsi di thread Default. Jika gagal, hasilnya "-" agar layar tidak crash. */
fun dekripsiAman(cipher: String?): String =
    if (cipher.isNullOrBlank()) "-" else runCatching { CryptoAes.decrypt(cipher) }.getOrDefault("-")

/** Dipanggil di thread Default. Field terenkripsi didekripsi di sini. */
fun DocumentSnapshot.toItem(): DaftarUlangItem = DaftarUlangItem(
    id = id,
    nama = dekripsiAman(getString("nama_siswa_enc")),
    nisn = dekripsiAman(getString("nisn_enc")),
    kelas = getString("kelas").orEmpty(),
    asal = getString("asal_sekolah").orEmpty(),
    jk = getString("jenis_kelamin").orEmpty(),
    tglLahir = dekripsiAman(getString("tanggal_lahir_enc")),
    wali = dekripsiAman(getString("nama_wali_enc")),
    waNo = dekripsiAman(getString("no_wa_enc")),
    status = getString("status") ?: Constants.STATUS_MENUNGGU,
    fileAkta = getString("file_akta").orEmpty(),
    fileKk = getString("file_kk").orEmpty(),
    catatan = getString("catatan").orEmpty(),
    dibuatMs = waktuMs(get("created_at"))
)

fun JSONObject.toDaftarUlangItem(): DaftarUlangItem = DaftarUlangItem(
    id = optString("id"),
    nama = dekripsiAman(optString("nama_siswa_enc")),
    nisn = dekripsiAman(optString("nisn_enc")),
    kelas = optString("kelas", "-"),
    asal = optString("asal_sekolah", "-"),
    jk = optString("jenis_kelamin", "-"),
    tglLahir = dekripsiAman(optString("tanggal_lahir_enc")),
    wali = dekripsiAman(optString("nama_wali_enc")),
    waNo = dekripsiAman(optString("no_wa_enc")),
    status = optString("status", Constants.STATUS_MENUNGGU),
    fileAkta = optString("file_akta").takeUnless { it == "null" }.orEmpty(),
    fileKk = optString("file_kk").takeUnless { it == "null" }.orEmpty(),
    catatan = optString("catatan").takeUnless { it == "null" }.orEmpty(),
    dibuatMs = runCatching { Instant.parse(optString("created_at")).toEpochMilli() }.getOrDefault(0L)
)

suspend fun List<DocumentSnapshot>.toItems(): List<DaftarUlangItem> =
    withContext(Dispatchers.Default) { map { it.toItem() } }

private fun waktuMs(v: Any?): Long = when (v) {
    is Timestamp -> v.toDate().time
    is Number -> v.toLong()
    else -> 0L
}

fun inisial(nama: String): String =
    nama.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

fun formatTanggal(ms: Long): String =
    if (ms <= 0L) "-"
    else SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(ms))

fun TextView.setBadgeStatus(status: String) {
    val (latar, warna) = when (status) {
        Constants.STATUS_DITERIMA -> R.drawable.bg_badge_success to R.color.sdn_green
        Constants.STATUS_DITOLAK -> R.drawable.bg_badge_danger to R.color.sdn_red
        Constants.STATUS_MENUNGGU -> R.drawable.bg_badge_warning to R.color.sdn_amber
        else -> R.drawable.bg_badge_neutral to R.color.sdn_gray_text
    }
    setBackgroundResource(latar)
    setTextColor(ContextCompat.getColor(context, warna))
    text = status
}

fun Fragment.hostActivity(): MainActivity = requireActivity() as MainActivity

/** Top bar admin. Ikon akun membuka Profil Admin, ikon notifikasi opsional. */
fun LayoutTopBarBinding.isiAdmin(
    fragment: Fragment,
    judul: String,
    subjudul: String,
    onNotif: (() -> Unit)? = null
) {
    tvTopTitle.text = judul
    tvTopSubtitle.text = subjudul
    btnNotif.visibility = if (onNotif != null) View.VISIBLE else View.GONE
    btnNotif.setOnClickListener { onNotif?.invoke() }
    // PERUBAHAN: di XML btnAccount bernilai gone, jadi harus ditampilkan lewat kode untuk admin
    btnAccount.visibility = View.VISIBLE
    btnAccount.setOnClickListener {
        fragment.hostActivity().openFragment(FragmentProfilAdmin(), addToBackStack = true)
    }
}

/** Memuat gambar dari URL tanpa library tambahan. Gambar yang sama tidak diunduh ulang. */
fun Fragment.muatGambar(url: String, target: ImageView) {
    if (url.isBlank() || target.tag == url) return
    target.tag = url
    viewLifecycleOwner.lifecycleScope.launch {
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        if (bmp != null && target.tag == url) target.setImageBitmap(bmp)
    }
}
