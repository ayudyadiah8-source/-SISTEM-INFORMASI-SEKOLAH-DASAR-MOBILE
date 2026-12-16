package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import hapsari.ayudyadiah.sdnpojok2app.Constants
import hapsari.ayudyadiah.sdnpojok2app.LoginActivity
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentBerandaBinding
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemSettingRowBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.isiPublik
import hapsari.ayudyadiah.sdnpojok2app.network.mainActivity
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONObject

class FragmentBeranda : Fragment() {

    private var _b: FragmentBerandaBinding? = null
    private val b get() = _b!!


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentBerandaBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiPublik(requireContext(), "SDN Pojok 2", "Kota Kediri")

        // Pintu masuk admin: ikon akun di top bar membuka layar Login
        b.topBar.btnAccount.visibility = View.VISIBLE
        b.topBar.btnAccount.setOnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }

        b.cardMenuDaftarUlang.setOnClickListener { mainActivity().pilihTab(R.id.nav_registrasi) }
        b.cardMenuLokasi.setOnClickListener { mainActivity().pilihTab(R.id.nav_profil_sekolah) }
        b.cardMenuBerita.setOnClickListener { mainActivity().openFragment(FragmentDaftarBerita(), addToBackStack = true) }

        barisMenu(b.rowPpdbPdf, R.drawable.ic_list_alt, "Daftar Siswa Diterima", "PPDB (PDF)", "/informasi-ppdb/pdf")
        barisMenu(b.rowProgram, R.drawable.ic_assignment, "Program Sekolah", "Program unggulan sekolah", "/program-sekolah")
        barisMenu(b.rowEkskul, R.drawable.ic_event, "Ekstrakurikuler", "Kegiatan di luar jam pelajaran", "/ekstrakurikuler")
        barisMenu(b.rowVisiMisi, R.drawable.ic_info, "Visi & Misi", "Arah dan tujuan sekolah", "/visi-misi")

        b.btnCekStatus.setOnClickListener { cekStatus() }

        muatJadwal()
    }

    private fun barisMenu(row: ItemSettingRowBinding, icon: Int, judul: String, sub: String, path: String) {
        row.ivIcon.setImageResource(icon)
        row.tvJudulRow.text = judul
        row.tvSubRow.text = sub
        row.switchRow.visibility = View.GONE
        row.root.setOnClickListener { bukaWeb(judul, path) }
    }

    private fun bukaWeb(judul: String, path: String) {
        mainActivity().openFragment(FragmentWebView.newInstance(judul, path), addToBackStack = true)
    }

    private fun muatJadwal() {
        Api.get(requireContext(), Api.url("/registrasi/info"), this, { tampilJadwal(it) }, { })
    }

    private fun tampilJadwal(json: JSONObject) {
        val bb = _b ?: return
        val dibuka = json.optBoolean("dibuka")
        bb.chipStatusPendaftaran.text = if (dibuka) "Dibuka" else "Ditutup"
        bb.chipStatusPendaftaran.setChipBackgroundColorResource(
            if (dibuka) R.color.sdn_green_light else R.color.sdn_red_light
        )
        bb.tvPeriodeDaftar.text = json.optString("periode", "-")
    }

    private fun cekStatus() {
        val nisn = b.etCekNisn.text?.toString()?.trim().orEmpty()
        if (nisn.length != 10 || !nisn.all(Char::isDigit)) {
            b.tilCekStatus.error = "NISN harus terdiri dari 10 digit"
            return
        }
        b.tilCekStatus.error = null

        Api.get(
            requireContext(), Api.url("/registrasi/cek?nisn=$nisn"), this@FragmentBeranda,
            { tampilStatus(it) },
            { toast(it) }
        )
    }

    private fun tampilStatus(json: JSONObject) {
        val bb = _b ?: return
        val data = json.optJSONObject("data")
        if (!json.optBoolean("success") || data == null) {
            bb.llHasilStatus.visibility = View.GONE
            toast(json.optString("message", "NISN tidak ditemukan"))
            return
        }
        bb.tvHasilNama.text = data.optString("nama_siswa")
        bb.tvHasilStatus.text = data.optString("status", Constants.STATUS_BELUM)
        bb.llHasilStatus.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
