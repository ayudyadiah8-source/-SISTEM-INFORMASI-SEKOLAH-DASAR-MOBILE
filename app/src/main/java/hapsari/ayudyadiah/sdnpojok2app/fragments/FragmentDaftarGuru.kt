package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentDaftarGuruBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.isiPublik
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import org.json.JSONArray
import org.json.JSONObject

class FragmentDaftarGuru : androidx.fragment.app.Fragment() {

    private var _b: FragmentDaftarGuruBinding? = null
    private val b get() = _b!!

    private val adapter = GuruAdapter()
    private var semuaGuru: List<Guru> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentDaftarGuruBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiPublik(requireContext(), "Daftar Guru", "Guru dan staf SDN Pojok 2")

        b.rvGuru.layoutManager = LinearLayoutManager(requireContext())
        b.rvGuru.adapter = adapter
        b.etCariGuru.doAfterTextChanged { terapkanFilter(it?.toString().orEmpty()) }

        b.progressGuru.visibility = View.VISIBLE
        Api.get(requireContext(), Api.url("/guru"), this, { tampilGuru(it) }, { gagalMuat(it) })
    }

    private fun tampilGuru(json: JSONObject) {
        val bb = _b ?: return
        bb.progressGuru.visibility = View.GONE
        val arr: JSONArray = json.optJSONArray("data") ?: JSONArray()
        semuaGuru = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Guru(
                nama = o.optString("nama"),
                nip = o.optString("nip", "-"),
                tugas = o.optString("tugas"),
                jenjang = o.optString("jenjang"),
                foto = o.optString("foto")
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?.let { Api.webUrl(it) }
            )
        }
        terapkanFilter(bb.etCariGuru.text?.toString().orEmpty())
    }

    private fun terapkanFilter(kata: String) {
        val q = kata.trim().lowercase()
        val hasil = if (q.isEmpty()) semuaGuru else semuaGuru.filter {
            it.nama.lowercase().contains(q) || it.tugas.lowercase().contains(q)
        }
        adapter.submitList(hasil)
        _b?.tvKosongGuru?.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun gagalMuat(pesan: String) {
        _b?.progressGuru?.visibility = View.GONE
        toast(pesan)
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
