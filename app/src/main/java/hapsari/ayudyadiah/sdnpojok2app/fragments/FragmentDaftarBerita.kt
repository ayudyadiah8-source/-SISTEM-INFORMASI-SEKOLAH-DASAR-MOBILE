package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentDaftarBeritaBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.isiPublik
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONArray
import org.json.JSONObject

class FragmentDaftarBerita : Fragment() {

    private var _b: FragmentDaftarBeritaBinding? = null
    private val b get() = _b!!
    private val adapter = BeritaAdapter { berita -> tampilDetail(berita) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentDaftarBeritaBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiPublik(requireContext(), "Berita & Artikel", "Informasi terbaru SDN Pojok 2")
        b.rvBerita.layoutManager = LinearLayoutManager(requireContext())
        b.rvBerita.adapter = adapter
        b.progressBerita.visibility = View.VISIBLE

        Api.get(requireContext(), Api.url("/berita"), this, { tampilBerita(it) }, { gagalMuat(it) })
    }

    private fun tampilBerita(json: JSONObject) {
        val bb = _b ?: return
        bb.progressBerita.visibility = View.GONE
        if (!json.optBoolean("success")) {
            gagalMuat(json.optString("message", "Berita tidak dapat dimuat"))
            return
        }

        val data: JSONArray = json.optJSONArray("data") ?: JSONArray()
        val berita = (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            BeritaItem(
                judul = item.optString("judul"),
                kategori = item.optString("kategori"),
                tanggal = item.optString("tanggal"),
                isi = item.optString("isi"),
                foto = item.optString("foto").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        adapter.submitList(berita)
        bb.tvKosongBerita.visibility = if (berita.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun tampilDetail(berita: BeritaItem) {
        val tanggal = berita.tanggal.takeIf { it.isNotBlank() && it != "null" } ?: "Tanggal tidak tersedia"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(berita.judul)
            .setMessage("${berita.kategori} - $tanggal\n\n${berita.isi}")
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun gagalMuat(pesan: String) {
        _b?.progressBerita?.visibility = View.GONE
        toast(pesan)
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
