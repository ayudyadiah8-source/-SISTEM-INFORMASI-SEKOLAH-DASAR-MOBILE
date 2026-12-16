package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentProfilSekolahBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.isiPublik
import hapsari.ayudyadiah.sdnpojok2app.network.mainActivity
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONObject
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

class FragmentProfilSekolah : androidx.fragment.app.Fragment() {

    private var _b: FragmentProfilSekolahBinding? = null
    private val b get() = _b!!

    private val sekolah = GeoPoint(-7.801640, 111.986870)

    // Titik sudut area sekolah. Ganti dengan koordinat hasil digitasi di OSM.
    private val areaSekolah = listOf(
        GeoPoint(-7.80150, 111.98660),
        GeoPoint(-7.80150, 111.98720),
        GeoPoint(-7.80190, 111.98720),
        GeoPoint(-7.80190, 111.98660)
    )

    private var posisiSaya: GeoPoint? = null
    private var polygon: Polygon? = null
    private var locationManager: LocationManager? = null
    private var locationListener: LocationListener? = null
    private var ruteMenungguLokasi = false

    private val izinLokasi = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        val diizinkan = hasil.values.any { it }
        if (!diizinkan) {
            ruteMenungguLokasi = false
            toast("Izin lokasi diperlukan")
        } else if (ruteMenungguLokasi) {
            ambilLokasiTerbaru()
        } else {
            ambilLokasi()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentProfilSekolahBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiPublik(requireContext(), "Profil Sekolah", "SDN Pojok 2 Kota Kediri")

        siapkanPeta()

        b.fabLokasiSaya.setOnClickListener { mintaLokasi() }
        b.btnArea.setOnClickListener { toggleArea() }
        b.btnRute.setOnClickListener { hitungRute() }
        b.btnProfilWeb.setOnClickListener {
            mainActivity().openFragment(
                FragmentWebView.newInstance("Profil Sekolah", "/profil"), addToBackStack = true
            )
        }

        Api.get(requireContext(), Api.url("/sekolah"), this, { tampilProfil(it) }, { toast(it) })
    }

    override fun onResume() {
        super.onResume()
        _b?.mapView?.onResume()
    }

    override fun onPause() {
        _b?.mapView?.onPause()
        super.onPause()
    }

    private fun siapkanPeta() {
        val peta = b.mapView
        peta.setTileSource(TileSourceFactory.MAPNIK)
        peta.setMultiTouchControls(true)
        peta.controller.setZoom(17.0)
        peta.controller.setCenter(sekolah)

        peta.overlays.add(Marker(peta).apply {
            position = sekolah
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "SDN Pojok 2 Kota Kediri"
        })

        polygon = Polygon(peta).apply {
            setPoints(areaSekolah + areaSekolah.first())
            fillPaint.color = 0x332563EB
            outlinePaint.color = ContextCompat.getColor(requireContext(), R.color.sdn_blue)
            outlinePaint.strokeWidth = 4f
        }
    }

    private fun toggleArea() {
        val area = polygon ?: return
        val peta = b.mapView
        if (peta.overlays.contains(area)) {
            peta.overlays.remove(area)
            b.btnArea.text = "Tampilkan Area"
        } else {
            peta.overlays.add(0, area)
            b.btnArea.text = "Sembunyikan Area"
        }
        peta.invalidate()
    }

    private fun adaIzinLokasi(): Boolean = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ).any { permission ->
        ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun mintaLokasi(untukRute: Boolean = false) {
        ruteMenungguLokasi = untukRute
        if (adaIzinLokasi()) {
            if (untukRute) ambilLokasiTerbaru() else ambilLokasi()
        } else {
            izinLokasi.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun ambilLokasi() {
        val manager = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val punyaIzinPresisi = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val providers = buildList {
            if (punyaIzinPresisi) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        val location = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        if (location == null) {
            toast("Lokasi belum terdeteksi. Nyalakan GPS lalu coba lagi")
            return
        }
        tampilkanLokasi(location)
    }

    @SuppressLint("MissingPermission")
    private fun ambilLokasiTerbaru() {
        val manager = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager = manager
        val punyaIzinPresisi = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val providers = buildList {
            if (punyaIzinPresisi) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            ruteMenungguLokasi = false
            toast("Nyalakan lokasi/GPS perangkat lalu coba lagi")
            return
        }

        _b?.tvInfoRute?.text = "Mencari lokasi terkini untuk rute..."
                lateinit var listener: LocationListener
        listener = LocationListener { location ->
            manager.removeUpdates(listener)
            locationListener = null
            tampilkanLokasi(location)
            if (ruteMenungguLokasi) {
                ruteMenungguLokasi = false
                bukaRute(posisiSaya ?: GeoPoint(location.latitude, location.longitude))
            }
        }
        locationListener = listener
        try {
            providers.forEach { provider ->
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            locationListener = null
            ruteMenungguLokasi = false
            toast("Izin lokasi diperlukan untuk membuat rute")
        } catch (_: IllegalArgumentException) {
            locationListener = null
            ruteMenungguLokasi = false
            toast("Provider lokasi tidak tersedia. Coba nyalakan GPS")
        }
    }

    private fun tampilkanLokasi(location: Location) {
        val titik = GeoPoint(location.latitude, location.longitude)
        posisiSaya = titik
        _b?.mapView?.controller?.animateTo(titik)
    }

    private fun hitungRute() {
        mintaLokasi(untukRute = true)
    }

    private fun bukaRute(awal: GeoPoint) {
        val destination = "${sekolah.latitude},${sekolah.longitude}"
        val origin = "${awal.latitude},${awal.longitude}"
        val directionsUrl = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&origin=$origin&destination=$destination&travelmode=driving"
        )
        val intent = Intent(Intent.ACTION_VIEW, directionsUrl)
        try {
            startActivity(intent)
        } catch (exception: ActivityNotFoundException) {
            toast("Aplikasi peta tidak tersedia")
        }
    }

    private fun tampilProfil(json: JSONObject) {
        val bb = _b ?: return
        val d = json.optJSONObject("data") ?: return
        bb.tvNamaSekolah.text = d.optString("nama")
        bb.tvAlamat.text = d.optString("alamat")
        bb.tvTelepon.text = d.optString("telepon")
        bb.tvVisi.text = d.optString("visi")
        bb.tvMisi.text = d.optString("misi")
    }

    override fun onDestroyView() {
        locationListener?.let { locationManager?.removeUpdates(it) }
        locationListener = null
        locationManager = null
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
