package hapsari.ayudyadiah.sdnpojok2app.admin

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.android.volley.Request
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentAbsensiGuruBinding
import hapsari.ayudyadiah.sdnpojok2app.ml.FaceEmbedder
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.setItems
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

class FragmentAbsensiGuru : Fragment() {

    private var _b: FragmentAbsensiGuruBinding? = null
    private val b get() = _b!!
    private val adapter = AbsensiAdapter()
    private var analyzerExecutor: ExecutorService? = null
    private val lastUiUpdate = AtomicLong(0L)
    private var faceEmbedder: FaceEmbedder? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var listGuru: List<Pair<String, String>> = emptyList()
    private var guruId: String? = null
    private var guruNama: String? = null
    private var lat: Double? = null
    private var lng: Double? = null
    private var faceVerified = false
    private var candidateLabel: String? = null
    private var candidateFrames = 0
    private var locationManager: LocationManager? = null

    private val locationListener: LocationListener = LocationListener { location ->
        locationManager?.removeUpdates(locationListener)
        tampilkanLokasi(location)
    }

    private val izinLokasi = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        if (hasil.values.any { it }) ambilLokasi() else toast("Izin lokasi diperlukan untuk absensi")
    }

    private val izinKamera = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        if (diizinkan) mulaiKamera()
        else _b?.tvStatusWajah?.text = "Izin kamera diperlukan untuk verifikasi wajah"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentAbsensiGuruBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiAdmin(this, "Absensi Guru", "Verifikasi wajah dan lokasi")
        b.rvAbsensi.layoutManager = LinearLayoutManager(requireContext())
        b.rvAbsensi.adapter = adapter
        b.actvPilihGuru.setOnItemClickListener { _, _, pos, _ ->
            val selected = listGuru.getOrNull(pos)
            guruId = selected?.first
            guruNama = selected?.second
            resetVerifikasiWajah()
            perbaruiStatusLabel()
            perbaruiTombol()
        }
        b.btnAbsen.setOnClickListener { absen() }
        perbaruiTombol()
        mintaLokasi()
        muatGuru()
        muatAbsensi()
        muatModelDanKamera()
    }

    private fun muatModelDanKamera() {
        try {
            faceEmbedder = FaceEmbedder(requireContext())
            val punyaIzin = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (punyaIzin) mulaiKamera() else izinKamera.launch(Manifest.permission.CAMERA)
        } catch (error: Exception) {
            b.tvStatusWajah.text = "Model wajah gagal dimuat: ${error.message ?: "periksa assets"}"
            perbaruiTombol()
        }
    }

    private fun mulaiKamera() {
        val context = context ?: return
        val model = faceEmbedder ?: return
        b.tvStatusWajah.text = "Arahkan wajah ke kamera"
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val currentBinding = _b ?: return@addListener
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                provider.unbindAll()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(currentBinding.previewAbsensi.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                val executor = Executors.newSingleThreadExecutor()
                analyzerExecutor = executor
                analysis.setAnalyzer(executor) { frame ->
                    try {
                        val prediction = model.classify(bitmapFromFrame(frame), frame.imageInfo.rotationDegrees)
                        val previous = lastUiUpdate.get()
                        val now = SystemClock.elapsedRealtime()
                        if (now - previous >= UI_UPDATE_INTERVAL_MS && lastUiUpdate.compareAndSet(previous, now)) {
                            activity?.runOnUiThread {
                                if (_b != null) prosesPrediksi(prediction)
                            }
                        }
                    } catch (error: Exception) {
                        activity?.runOnUiThread {
                            _b?.tvStatusWajah?.text =
                                "Gagal menganalisis wajah: ${error.message ?: "format model tidak cocok"}"
                        }
                    } finally {
                        frame.close()
                    }
                }
                provider.bindToLifecycle(
                    viewLifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis
                )
                imageAnalysis = analysis
            } catch (error: Exception) {
                currentBinding.tvStatusWajah.text =
                    "Kamera gagal dibuka: ${error.message ?: "periksa izin kamera"}"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bitmapFromFrame(frame: ImageProxy): Bitmap {
        require(frame.format == PixelFormat.RGBA_8888) {
            "CameraX tidak menghasilkan frame RGBA."
        }
        val plane = frame.planes.first()
        require(plane.pixelStride >= 4) { "Stride frame RGBA tidak valid." }
        val buffer = plane.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val lastPixelOffset =
            (frame.height - 1) * plane.rowStride + (frame.width - 1) * plane.pixelStride
        require(bytes.size >= lastPixelOffset + 4) { "Buffer frame RGBA tidak lengkap." }

        val pixels = IntArray(frame.width * frame.height)
        for (y in 0 until frame.height) {
            for (x in 0 until frame.width) {
                val offset = y * plane.rowStride + x * plane.pixelStride
                val red = bytes[offset].toInt() and 0xFF
                val green = bytes[offset + 1].toInt() and 0xFF
                val blue = bytes[offset + 2].toInt() and 0xFF
                val alpha = bytes[offset + 3].toInt() and 0xFF
                pixels[y * frame.width + x] =
                    (alpha shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }
        return Bitmap.createBitmap(pixels, frame.width, frame.height, Bitmap.Config.ARGB_8888)
    }
    private fun prosesPrediksi(prediction: FaceEmbedder.Prediction) {
        val target = guruNama
        if (target == null) {
            b.tvStatusWajah.text = "Pilih guru, lalu arahkan wajah ke kamera"
            resetVerifikasiWajah()
            perbaruiTombol()
            return
        }
        val labelWajah = faceEmbedder?.labels?.firstOrNull { label -> labelCocokDenganGuru(label, target) }
        if (labelWajah == null) {
            b.tvStatusWajah.text = "Label wajah untuk $target belum ada di labels.txt"
            resetVerifikasiWajah()
            perbaruiTombol()
            return
        }
        val tidakDikenali = prediction.label.contains("tidak dikenali", ignoreCase = true)
        val cocok = !tidakDikenali &&
            prediction.label.equals(labelWajah, ignoreCase = true) &&
            prediction.confidence >= MIN_CONFIDENCE
        if (cocok) {
            if (candidateLabel == prediction.label) candidateFrames++ else {
                candidateLabel = prediction.label
                candidateFrames = 1
            }
            faceVerified = candidateFrames >= REQUIRED_STABLE_FRAMES
            val percent = (prediction.confidence * 100).toInt()
            b.tvStatusWajah.text = if (faceVerified) {
                "Wajah $target terverifikasi ($percent%)"
            } else {
                "Memastikan wajah $target... ($percent%)"
            }
        } else {
            resetVerifikasiWajah()
            val percent = (prediction.confidence * 100).toInt()
            b.tvStatusWajah.text = if (tidakDikenali || prediction.confidence < MIN_CONFIDENCE) {
                "Prediksi: ${prediction.label} (${percent}%). Perlu wajah $target >= 80%."
            } else {
                "Wajah ${prediction.label} tidak cocok dengan $target (${percent}%)."
            }
        }
        perbaruiTombol()
    }

    private fun perbaruiStatusLabel() {
        val target = guruNama ?: return
        if (faceEmbedder?.labels?.any { label -> labelCocokDenganGuru(label, target) } != true) {
            b.tvStatusWajah.text = "Label wajah untuk $target belum ada di labels.txt"
        } else {
            b.tvStatusWajah.text = "Arahkan wajah $target ke kamera"
        }
    }

    private fun labelCocokDenganGuru(label: String, namaGuru: String): Boolean {
        if (label.contains("tidak dikenali", ignoreCase = true)) return false
        return label.equals(namaGuru, ignoreCase = true) ||
            namaGuru.split(Regex("\\s+")).any { kata -> kata.equals(label, ignoreCase = true) }
    }

    private fun resetVerifikasiWajah() {
        faceVerified = false
        candidateLabel = null
        candidateFrames = 0
    }

    private fun mintaLokasi() {
        val context = requireContext()
        val punyaIzin = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ).any { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
        if (punyaIzin) ambilLokasi() else izinLokasi.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    @SuppressLint("MissingPermission")
    private fun ambilLokasi() {
        val manager = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager = manager
        val hasFineLocation = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val providersDiizinkan = buildList {
            if (hasFineLocation) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        val providers = providersDiizinkan.filter { provider ->
            runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
        }
        val locationTerakhir = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        if (locationTerakhir != null && System.currentTimeMillis() - locationTerakhir.time <= 120_000L) {
            tampilkanLokasi(locationTerakhir)
            return
        }
        val bb = _b ?: return
        bb.chipLokasi.text = if (providers.isEmpty()) "GPS belum aktif" else "Mencari lokasi..."
        bb.chipLokasi.setChipBackgroundColorResource(R.color.sdn_amber_light)
        perbaruiTombol()
        if (providers.isEmpty()) {
            toast("Nyalakan lokasi/GPS perangkat lalu coba lagi")
            return
        }
        try {
            providers.forEach { provider ->
                manager.requestSingleUpdate(provider, locationListener, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            toast("Izin lokasi diperlukan untuk absensi")
        } catch (_: IllegalArgumentException) {
            toast("Provider lokasi tidak tersedia. Coba nyalakan GPS")
        }
    }

    private fun tampilkanLokasi(location: Location) {
        val bb = _b ?: return
        lat = location.latitude
        lng = location.longitude
        bb.chipLokasi.text = "Lokasi terdeteksi"
        bb.chipLokasi.setChipBackgroundColorResource(R.color.sdn_green_light)
        bb.tvInfoLokasi.text = "Koordinat %.5f, %.5f".format(location.latitude, location.longitude)
        perbaruiTombol()
    }

    private fun perbaruiTombol() {
        _b?.btnAbsen?.isEnabled = guruId != null && lat != null && lng != null && faceVerified
    }

    private fun muatGuru() {
        Api.get(requireContext(), Api.url("/guru"), this, { tampilGuru(it) }, { toast(it) })
    }

    private fun tampilGuru(json: JSONObject) {
        val bb = _b ?: return
        val arr = json.optJSONArray("data") ?: JSONArray()
        listGuru = (0 until arr.length()).map { index ->
            val item = arr.getJSONObject(index)
            item.optString("id") to item.optString("nama")
        }
        bb.actvPilihGuru.setItems(listGuru.map { it.second }.toTypedArray())
    }

    private fun absen() {
        if (!faceVerified) {
            toast("Verifikasi wajah harus berhasil sebelum absen")
            return
        }
        val id = guruId ?: return
        val latitude = lat ?: return
        val longitude = lng ?: return
        b.progressAbsen.visibility = View.VISIBLE
        b.btnAbsen.isEnabled = false
        AdminApi.request(
            this, Request.Method.POST, "/absensi",
            mapOf("guru_id" to id, "lat" to latitude.toString(), "lng" to longitude.toString()),
            { json ->
                _b?.progressAbsen?.visibility = View.GONE
                toast(json.optString("message", "Absensi tercatat"))
                muatAbsensi()
                perbaruiTombol()
            },
            {
                _b?.progressAbsen?.visibility = View.GONE
                perbaruiTombol()
                toast(it)
            }
        )
    }

    private fun muatAbsensi() {
        AdminApi.request(
            this, Request.Method.GET, "/absensi/hari-ini", null,
            { tampilAbsensi(it) }, { toast(it) }
        )
    }

    private fun tampilAbsensi(json: JSONObject) {
        val bb = _b ?: return
        val arr = json.optJSONArray("data") ?: JSONArray()
        val items = (0 until arr.length()).map { index ->
            val item = arr.getJSONObject(index)
            AbsensiItem(
                nama = item.optString("nama"),
                waktu = item.optString("waktu"),
                status = item.optString("status")
            )
        }
        adapter.submitList(items)
        bb.tvKosongAbsensi.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        imageAnalysis?.clearAnalyzer()
        cameraProvider?.unbindAll()
        imageAnalysis = null
        cameraProvider = null
        analyzerExecutor?.shutdownNow()
        analyzerExecutor = null
        faceEmbedder?.close()
        faceEmbedder = null
        locationManager?.removeUpdates(locationListener)
        locationManager = null
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }

    private companion object {
        const val MIN_CONFIDENCE = 0.80f
        const val REQUIRED_STABLE_FRAMES = 3
        const val UI_UPDATE_INTERVAL_MS = 300L
    }
}