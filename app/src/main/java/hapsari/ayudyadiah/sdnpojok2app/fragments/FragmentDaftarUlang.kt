package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import hapsari.ayudyadiah.sdnpojok2app.AppConfig
import hapsari.ayudyadiah.sdnpojok2app.Constants
import hapsari.ayudyadiah.sdnpojok2app.CryptoAes
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentDaftarUlangBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.mainActivity
import hapsari.ayudyadiah.sdnpojok2app.network.setItems
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class FragmentDaftarUlang : Fragment() {

    private var _b: FragmentDaftarUlangBinding? = null
    private val b get() = _b!!

    private var langkah = 0
    private var noPendaftaran = ""
    private var nisnAsli = ""              // hanya di memori, tidak pernah disimpan
    private var jenisKelamin = ""
    private var berkasAkta: File? = null
    private var berkasKk: File? = null
    private var jenisAktif = "akta"

    private val galeri = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) simpanDariGaleri(uri, jenisAktif)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentDaftarUlangBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Hasil dari FragmentCameraCapture
        parentFragmentManager.setFragmentResultListener("foto_akta", viewLifecycleOwner) { _, bundle ->
            bundle.getString("path")?.let { prosesFoto("akta", File(it)) }
        }
        parentFragmentManager.setFragmentResultListener("foto_kk", viewLifecycleOwner) { _, bundle ->
            bundle.getString("path")?.let { prosesFoto("kk", File(it)) }
        }

        b.uploadAkta.tvJudulBerkas.text = "Akta Kelahiran"
        b.uploadKk.tvJudulBerkas.text = "Kartu Keluarga"
        b.uploadAkta.btnKamera.setOnClickListener { bukaKamera("akta") }
        b.uploadAkta.btnGaleri.setOnClickListener { bukaGaleri("akta") }
        b.uploadKk.btnKamera.setOnClickListener { bukaKamera("kk") }
        b.uploadKk.btnGaleri.setOnClickListener { bukaGaleri("kk") }

        b.actvKelas.setItems(arrayOf("Kelas 1", "Kelas 2", "Kelas 3", "Kelas 4", "Kelas 5", "Kelas 6"))
        b.tgJenisKelamin.addOnButtonCheckedListener { _, id, checked ->
            if (checked) jenisKelamin = if (id == R.id.btnLaki) "L" else "P"
        }
        b.etTanggalLahir.setOnClickListener { pilihTanggalLahir() }

        b.btnCekNisn.setOnClickListener { cekNisn() }
        b.btnKembali.setOnClickListener { tampilLangkah(langkah - 1) }
        b.btnLanjut.setOnClickListener { lanjut() }

        b.llForm.visibility = View.GONE

        b.actvAsalSekolah.setItems(
            arrayOf(
                "TK Dharma Wanita Kediri",
                "TK Pembina Kediri",
                "TK Aisyiyah Kediri",
                "TK Kartika Kediri"
            )
        )
        b.actvAsalSekolah.threshold = 1
    }

    // ---------- Langkah 0: cek NISN ----------

    private fun cekNisn() {
        val nisn = b.etNisnCek.text?.toString()?.trim().orEmpty()
        if (nisn.length != 10 || !nisn.all(Char::isDigit)) {
            tampilPesanNisn("NISN harus terdiri dari 10 digit")
            return
        }
        b.progressCek.visibility = View.VISIBLE
        b.btnCekNisn.isEnabled = false
        b.tvPesanNisn.visibility = View.GONE
        nisnAsli = nisn

        Api.get(
            requireContext(), Api.url("/registrasi/cek?nisn=$nisn"), this@FragmentDaftarUlang,
            { hasilCek(it) },
            { gagalCek(it) }
        )
    }

    private fun hasilCek(json: JSONObject) {
        val bb = _b ?: return
        bb.progressCek.visibility = View.GONE
        bb.btnCekNisn.isEnabled = true

        if (!json.optBoolean("success")) {
            gagalCek(json.optString("message", "NISN tidak ditemukan"))
            return
        }
        if (!json.optBoolean("dibuka")) {
            gagalCek("Jadwal daftar ulang sedang ditutup")
            return
        }
        val d = json.optJSONObject("data") ?: run {
            gagalCek("Data tidak ditemukan")
            return
        }
        if (!d.optBoolean("boleh_daftar_ulang", !d.optBoolean("sudah_daftar_ulang"))) {
            val status = d.optString("status", "Menunggu Verifikasi")
            val pesan = when (status) {
                "Diterima", "Disetujui" -> "Daftar ulang siswa sudah diterima. Formulir tidak dapat dikirim lagi."
                "Ditolak" -> "Pengajuan sebelumnya ditolak. Silakan kirim ulang data daftar ulang."
                else -> "Daftar ulang siswa masih berstatus $status. Tunggu verifikasi admin sebelum mengirim lagi."
            }
            gagalCek(pesan)
            return
        }

        noPendaftaran = d.optString("no_pendaftaran")
        bb.etNoPendaftaran.setText(noPendaftaran)
        bb.etNisn.setText(nisnAsli)
        bb.etNamaSiswa.setText(d.optString("nama_siswa"))
        listOf(bb.etNoPendaftaran, bb.etNisn, bb.etNamaSiswa, bb.etNisnCek).forEach { it.isEnabled = false }
        bb.btnCekNisn.visibility = View.GONE
        bb.llForm.visibility = View.VISIBLE
        tampilLangkah(1)
    }

    private fun gagalCek(pesan: String) {
        val bb = _b ?: return
        bb.progressCek.visibility = View.GONE
        bb.btnCekNisn.isEnabled = true
        tampilPesanNisn(pesan)
    }

    private fun tampilPesanNisn(pesan: String) {
        val bb = _b ?: return
        bb.tvPesanNisn.text = pesan
        bb.tvPesanNisn.visibility = View.VISIBLE
    }

    // ---------- Navigasi langkah ----------

    private fun tampilLangkah(n: Int) {
        val bb = _b ?: return
        langkah = n
        bb.llStep1.visibility = if (n == 1) View.VISIBLE else View.GONE
        bb.llStep2.visibility = if (n == 2) View.VISIBLE else View.GONE
        bb.llStep3.visibility = if (n == 3) View.VISIBLE else View.GONE

        listOf(bb.tvStep1, bb.tvStep2, bb.tvStep3).forEachIndexed { i, tv ->
            val aktif = i + 1 <= n
            tv.setBackgroundResource(if (aktif) R.drawable.bg_circle_navy else R.drawable.bg_circle_gray)
            tv.setTextColor(
                ContextCompat.getColor(requireContext(), if (aktif) R.color.sdn_white else R.color.sdn_gray_text)
            )
        }

        bb.btnKembali.visibility = if (n <= 1) View.GONE else View.VISIBLE
        bb.btnLanjut.text = if (n == 3) "Kirim Pendaftaran" else "Lanjut"
        if (n == 3) isiRingkasan()
    }

    private fun lanjut() {
        when (langkah) {
            1 -> if (validasiData()) tampilLangkah(2)
            2 -> {
                if (berkasAkta != null && berkasKk != null) {
                    tampilLangkah(3)
                } else {
                    toast("Akta dan KK wajib dilampirkan")
                }
            }
            3 -> kirim()
            else -> Unit
        }
    }

    private fun validasiData(): Boolean {
        val bb = _b ?: return false
        val tglLahir = bb.etTanggalLahir.text?.toString()?.trim().orEmpty()
        val kelas = bb.actvKelas.text?.toString()?.trim().orEmpty()
        val asal = bb.actvAsalSekolah.text?.toString()?.trim().orEmpty()
        val namaWali = bb.etNamaWali.text?.toString()?.trim().orEmpty()
        val noWa = bb.etNoWhatsapp.text?.toString()?.trim().orEmpty()

        val pesan = when {
            jenisKelamin.isEmpty() -> "Pilih jenis kelamin"
            tglLahir.isEmpty() -> "Isi tanggal lahir"
            kelas.isEmpty() -> "Pilih kelas"
            asal.isEmpty() -> "Isi asal sekolah"
            namaWali.isEmpty() -> "Isi nama wali"
            noWa.length < 9 -> "Isi nomor WhatsApp yang valid"
            else -> null
        }
        if (pesan != null) {
            toast(pesan)
            return false
        }
        return true
    }

    private fun isiRingkasan() {
        val bb = _b ?: return
        bb.tvRingkasan.text = buildString {
            appendLine("Nama siswa: ${bb.etNamaSiswa.text}")
            appendLine("Kelas: ${bb.actvKelas.text}")
            appendLine("Nama wali: ${bb.etNamaWali.text}")
            appendLine("Akta Kelahiran: ${if (berkasAkta != null) "terlampir" else "belum"}")
            append("Kartu Keluarga: ${if (berkasKk != null) "terlampir" else "belum"}")
        }
    }

    private fun pilihTanggalLahir() {
        val kal = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, y, m, d ->
                _b?.etTanggalLahir?.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
            },
            kal.get(Calendar.YEAR) - 7,
            kal.get(Calendar.MONTH),
            kal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // ---------- Berkas ----------

    private fun bukaGaleri(jenis: String) {
        jenisAktif = jenis
        galeri.launch("image/*")
    }

    private fun bukaKamera(jenis: String) {
        val tag = "camera_capture_$jenis"
        if (parentFragmentManager.findFragmentByTag(tag) != null) {
            return
        }
        FragmentCameraCapture.newInstance(jenis).show(parentFragmentManager, tag)
    }

    private fun simpanDariGaleri(uri: Uri, jenis: String) {
        val ctx = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            val mentah = withContext(Dispatchers.IO) {
                val f = File(ctx.cacheDir, "galeri_${jenis}_${System.currentTimeMillis()}")
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    f.outputStream().use { output -> input.copyTo(output) }
                }
                f
            }
            prosesFoto(jenis, mentah)
        }
    }

    private fun prosesFoto(jenis: String, mentah: File) {
        val ctx = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            val hasil = withContext(Dispatchers.IO) { kompres(mentah, jenis, ctx.cacheDir) }
            if (hasil == null) {
                toast("Gambar tidak dapat dibaca")
                return@launch
            }
            pasangBerkas(jenis, hasil)
        }
    }

    private fun pasangBerkas(jenis: String, file: File) {
        val bb = _b ?: return
        if (jenis == "akta") berkasAkta = file else berkasKk = file

        val ui = if (jenis == "akta") bb.uploadAkta else bb.uploadKk
        ui.llPlaceholder.visibility = View.GONE
        ui.ivPreview.visibility = View.VISIBLE
        ui.ivPreview.setImageURI(Uri.fromFile(file))
        // Hasil validasi TFLite (Batch 4) akan ditampilkan di chipHasilAi
        ui.chipHasilAi.visibility = View.GONE
    }

    // ---------- Kirim ----------

    private fun kirim() {
        val bb = _b ?: return
        if (!bb.cbPernyataan.isChecked) {
            toast("Centang pernyataan terlebih dahulu")
            return
        }
        val akta = berkasAkta ?: return
        val kk = berkasKk ?: return

        val nama = bb.etNamaSiswa.text.toString().trim()
        val tgl = bb.etTanggalLahir.text.toString().trim()
        val kelas = bb.actvKelas.text.toString().trim()
        val asal = bb.actvAsalSekolah.text.toString().trim()
        val namaWali = bb.etNamaWali.text.toString().trim()
        val noWa = bb.etNoWhatsapp.text.toString().trim()
        val nisn = nisnAsli
        val tokenFcm = requireContext()
            .getSharedPreferences(Constants.PREFS_FCM, Context.MODE_PRIVATE)
            .getString(Constants.KEY_FCM_TOKEN, "").orEmpty()

        setKirim(true)
        viewLifecycleOwner.lifecycleScope.launch {
            // Data sensitif dienkripsi AES. Hasil Base64 berupa ASCII, jadi aman untuk multipart.
            val teks: Map<String, String> = withContext(Dispatchers.Default) {
                mapOf(
                    "no_pendaftaran" to noPendaftaran,
                    "nisn_hash" to CryptoAes.hashPencarian(nisn),
                    "nisn_enc" to CryptoAes.encrypt(nisn),
                    "nama_siswa_enc" to CryptoAes.encrypt(nama),
                    "tanggal_lahir_enc" to CryptoAes.encrypt(tgl),
                    "nama_wali_enc" to CryptoAes.encrypt(namaWali),
                    "no_wa_enc" to CryptoAes.encrypt(noWa),
                    "jenis_kelamin" to jenisKelamin,
                    "kelas" to kelas,
                    "asal_sekolah" to asal,
                    "fcm_token" to tokenFcm
                )
            }
            try {
                val hash = teks.getValue("nisn_hash")
                val aktaBytes = withContext(Dispatchers.IO) { akta.readBytes() }
                val aktaUpload = mintaUrlUpload(hash, "akta")
                val bucket = aktaUpload.getString("bucket")
                uploadKeSignedUrl(
                    bucket = bucket,
                    path = aktaUpload.getString("path"),
                    token = aktaUpload.getString("token"),
                    data = aktaBytes
                )

                val kkBytes = withContext(Dispatchers.IO) { kk.readBytes() }
                val kkUpload = mintaUrlUpload(hash, "kk")
                require(kkUpload.getString("bucket") == bucket) { "Bucket dokumen tidak konsisten" }
                uploadKeSignedUrl(
                    bucket = bucket,
                    path = kkUpload.getString("path"),
                    token = kkUpload.getString("token"),
                    data = kkBytes
                )

                val payload = JSONObject().apply {
                    teks.forEach { (key, value) -> put(key, value) }
                    put("file_akta_path", aktaUpload.getString("path"))
                    put("file_kk_path", kkUpload.getString("path"))
                }
                val response = kirimJson(payload)
                berhasilKirim(response.toString())
            } catch (exception: Exception) {
                gagalKirim(exception.message ?: "Gagal mengunggah dokumen")
            }
        }
    }

    private suspend fun uploadKeSignedUrl(
        bucket: String,
        path: String,
        token: String,
        data: ByteArray
    ): Unit = withContext(Dispatchers.IO) {
        require(AppConfig.SUPABASE_URL.isNotBlank()) { "SUPABASE_URL belum diatur di local.properties" }

        val encodedBucket = URLEncoder.encode(bucket, "UTF-8").replace("+", "%20")
        val encodedPath = path.split("/").joinToString("/") {
            URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val encodedToken = URLEncoder.encode(token, "UTF-8")
        val uploadUrl = "${AppConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/upload/sign/$encodedBucket/$encodedPath?token=$encodedToken"
        val connection = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "image/jpeg")
            setRequestProperty("x-upsert", "false")
        }

        try {
            connection.outputStream.use { output -> output.write(data) }
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IOException("Upload dokumen gagal (HTTP $statusCode)${if (detail.isBlank()) "" else ": $detail"}")
            }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun mintaUrlUpload(nisnHash: String, jenis: String): JSONObject =
        postJson(Api.url("/registrasi/upload-url"), JSONObject().apply {
            put("nisn_hash", nisnHash)
            put("jenis", jenis)
        })

    private suspend fun kirimJson(payload: JSONObject): JSONObject =
        postJson(Api.url("/registrasi"), payload)

    private suspend fun postJson(url: String, payload: JSONObject): JSONObject =
        suspendCancellableCoroutine { continuation ->
            Api.postJson(
                requireContext(), url, this@FragmentDaftarUlang, payload,
                onOk = { response ->
                    if (continuation.isActive) continuation.resume(response)
                },
                onErr = { message ->
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException(message))
                }
            )
            continuation.invokeOnCancellation { Api.cancel(this@FragmentDaftarUlang) }
        }

    private fun berhasilKirim(body: String) {
        setKirim(false)
        val json = try { JSONObject(body) } catch (e: Exception) { null }
        if (json?.optBoolean("success") == true) {
            toast("Pendaftaran ulang berhasil dikirim")
            mainActivity().pilihTab(R.id.nav_beranda)
        } else {
            toast(json?.optString("message")?.takeIf { it.isNotBlank() } ?: "Pengiriman gagal, coba lagi")
        }
    }

    private fun gagalKirim(pesan: String) {
        setKirim(false)
        toast(pesan)
    }

    private fun setKirim(aktif: Boolean) {
        val bb = _b ?: return
        bb.progressKirim.visibility = if (aktif) View.VISIBLE else View.GONE
        bb.btnLanjut.isEnabled = !aktif
        bb.btnKembali.isEnabled = !aktif
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}

/** Decode foto dokumen dengan sampling agar gambar kamera besar tidak membuat aplikasi kehabisan memori. */
private fun kompres(sumber: File, jenis: String, dir: File): File? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(sumber.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }

    val batasPanjang = 1280
    var inSampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > batasPanjang * 2) {
        inSampleSize *= 2
    }
    val options = BitmapFactory.Options().apply {
        this.inSampleSize = inSampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    val asli = BitmapFactory.decodeFile(sumber.absolutePath, options) ?: return null
    var hasil: Bitmap? = null

    return try {
        val putaran = when (
            ExifInterface(sumber.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val skala = minOf(1f, batasPanjang.toFloat() / maxOf(asli.width, asli.height))
        val matrix = Matrix().apply {
            postScale(skala, skala)
            postRotate(putaran)
        }
        hasil = Bitmap.createBitmap(asli, 0, 0, asli.width, asli.height, matrix, true)

        val fileHasil = File(dir, "berkas_${jenis}_${System.currentTimeMillis()}.jpg")
        val berhasilDisimpan = fileHasil.outputStream().use { output ->
            hasil?.compress(Bitmap.CompressFormat.JPEG, 80, output) == true
        }
        if (berhasilDisimpan) fileHasil else null
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    } finally {
        if (hasil !== asli) hasil?.recycle()
        asli.recycle()
    }
}
