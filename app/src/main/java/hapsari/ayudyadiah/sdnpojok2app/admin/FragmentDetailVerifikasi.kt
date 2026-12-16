package hapsari.ayudyadiah.sdnpojok2app.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.android.volley.Request
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import hapsari.ayudyadiah.sdnpojok2app.Constants
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentDetailVerifikasiBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONObject

class FragmentDetailVerifikasi : Fragment() {

    private var _b: FragmentDetailVerifikasiBinding? = null
    private val b get() = _b!!

    private val docId by lazy { requireArguments().getString(ARG_ID).orEmpty() }
    companion object {
        private const val ARG_ID = "id"

        fun newInstance(id: String) = FragmentDetailVerifikasi().apply {
            arguments = bundleOf(ARG_ID to id)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentDetailVerifikasiBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        b.toolbarDetail.setNavigationIcon(R.drawable.ic_arrow_back)
        b.toolbarDetail.setNavigationOnClickListener { parentFragmentManager.popBackStack() }

        // Hasil analisis TFLite dokumen diisi di Batch 4
        b.chipAi1.text = "Belum diperiksa"
        b.chipAi2.text = "Belum diperiksa"

        b.btnSetujui.setOnClickListener { konfirmasi(Constants.STATUS_DITERIMA) }
        b.btnTolak.setOnClickListener { konfirmasi(Constants.STATUS_DITOLAK) }

        muat()
    }

    private fun muat() {
        AdminApi.request(
            this, Request.Method.GET, "/admin/daftar-ulang/$docId", null,
            { json ->
                val item: JSONObject? = json.optJSONObject("data")
                if (item == null) {
                    toast("Data daftar ulang tidak ditemukan")
                    return@request
                }
                _b?.let { tampil(it, item.toDaftarUlangItem()) }
            },
            { toast(it) }
        )
    }

    private fun tampil(bb: FragmentDetailVerifikasiBinding, d: DaftarUlangItem) {
        bb.tvJenisPengajuan.text = "Daftar Ulang"
        bb.tvBadgeStatusDetail.setBadgeStatus(d.status)
        bb.tvDetailNama.text = d.nama
        bb.tvDetailNisn.text = d.nisn
        bb.tvDetailTglLahir.text = d.tglLahir
        bb.tvDetailKelas.text = d.kelas
        bb.tvDetailAsal.text = d.asal
        bb.tvDetailWali.text = d.wali
        bb.tvDetailWa.text = d.waNo
        bb.tvDetailDiajukan.text = formatTanggal(d.dibuatMs)

        bb.tvLabelDok1.text = "Akta Kelahiran"
        bb.tvLabelDok2.text = "Kartu Keluarga"
        muatGambar(d.fileAkta, bb.ivDokumen1)
        muatGambar(d.fileKk, bb.ivDokumen2)

        val menunggu = d.status == Constants.STATUS_MENUNGGU
        bb.btnSetujui.visibility = if (menunggu) View.VISIBLE else View.GONE
        bb.btnTolak.visibility = if (menunggu) View.VISIBLE else View.GONE
        bb.tilCatatan.visibility = if (menunggu) View.VISIBLE else View.GONE
        if (!menunggu && d.catatan.isNotEmpty()) bb.etCatatan.setText(d.catatan)
    }

    private fun konfirmasi(statusBaru: String) {
        val catatan = b.etCatatan.text?.toString()?.trim().orEmpty()
        if (statusBaru == Constants.STATUS_DITOLAK && catatan.isEmpty()) {
            b.tilCatatan.error = "Isi alasan penolakan agar wali mengetahui"
            return
        }
        b.tilCatatan.error = null

        val disetujui = statusBaru == Constants.STATUS_DITERIMA
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (disetujui) "Setujui pendaftaran?" else "Tolak pendaftaran?")
            .setMessage("Wali akan menerima notifikasi status pendaftaran.")
            .setPositiveButton("Ya") { _, _ -> kirimKeputusan(statusBaru, catatan) }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun kirimKeputusan(statusBaru: String, catatan: String) {
        aktifkanTombol(false)
        AdminApi.request(
            this, Request.Method.POST,
            "/admin/daftar-ulang/$docId/validasi",
            mapOf("status" to statusBaru, "catatan" to catatan),
            {
                toast("Status diubah menjadi $statusBaru")
                parentFragmentManager.popBackStack()
            },
            {
                aktifkanTombol(true)
                toast(it)
            }
        )
    }

    private fun aktifkanTombol(aktif: Boolean) {
        _b?.let {
            it.btnSetujui.isEnabled = aktif
            it.btnTolak.isEnabled = aktif
        }
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
