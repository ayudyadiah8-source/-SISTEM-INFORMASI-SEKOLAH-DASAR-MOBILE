package hapsari.ayudyadiah.sdnpojok2app.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.android.volley.Request
import com.google.firebase.auth.FirebaseAuth
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentAdminBerandaBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FragmentAdminBeranda : Fragment() {

    private var _b: FragmentAdminBerandaBinding? = null
    private val b get() = _b!!

    private val terbaruAdapter = DaftarUlangAdapter { item ->
        hostActivity().openFragment(FragmentDetailVerifikasi.newInstance(item.id), addToBackStack = true)
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentAdminBerandaBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        b.topBar.isiAdmin(this, "Dashboard", "SDN Pojok 2 Kota Kediri") {
            hostActivity().pilihTab(R.id.nav_verifikasi)
        }

        val nama = FirebaseAuth.getInstance().currentUser?.email?.substringBefore("@") ?: "Admin"
        b.tvSapaAdmin.text = "Halo, $nama"
        b.tvTanggalAdmin.text = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).format(Date())

        b.rvTerbaru.layoutManager = LinearLayoutManager(requireContext())
        b.rvTerbaru.adapter = terbaruAdapter

        b.cardGuruAdmin.setOnClickListener { hostActivity().pilihTab(R.id.nav_guru) }
        b.btnLihatSemua.setOnClickListener { hostActivity().pilihTab(R.id.nav_verifikasi) }

        muatDashboard()
    }

    private fun muatDashboard() {
        AdminApi.request(
            this, Request.Method.GET, "/admin/dashboard", null,
            { json ->
                tampilRingkasan(json)
                val data: JSONArray = json.optJSONArray("data") ?: JSONArray()
                terbaruAdapter.submitList((0 until data.length()).mapNotNull { data.optJSONObject(it)?.toDaftarUlangItem() })
                _b?.tvKosongTerbaru?.visibility = if (data.length() == 0) View.VISIBLE else View.GONE
            },
            { toast(it) }
        )
    }

    private fun tampilRingkasan(json: JSONObject) {
        val bb = _b ?: return
        val guru = json.optInt("total_guru")
        val hadir = json.optInt("hadir_hari_ini")
        bb.tvTotalPpdb.text = json.optInt("total_ppdb").toString()
        bb.tvTotalMenunggu.text = json.optInt("menunggu").toString()
        bb.tvTotalDisetujui.text = json.optInt("disetujui").toString()
        bb.tvTotalDitolak.text = json.optInt("ditolak").toString()
        bb.tvHadirHariIni.text = "$hadir dari $guru guru hadir"
        bb.progressHadir.setProgressCompat(if (guru > 0) hadir * 100 / guru else 0, true)
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
