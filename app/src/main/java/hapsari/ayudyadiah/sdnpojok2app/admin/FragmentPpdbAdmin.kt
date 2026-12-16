package hapsari.ayudyadiah.sdnpojok2app.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.android.volley.Request
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import hapsari.ayudyadiah.sdnpojok2app.CryptoAes
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentPpdbAdminBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.setItems
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class FragmentPpdbAdmin : Fragment() {

    private var _b: FragmentPpdbAdminBinding? = null
    private val b get() = _b!!

    private var semua: List<PpdbItem> = emptyList()
    private var periodeFilter: String? = null
    private val periodeOpsi = mutableListOf(SEMUA_PERIODE)

    private val adapter = PpdbAdapter(
        onEdit = { item ->
            DialogFormPpdb.tampilkan(requireContext(), layoutInflater, item) { data ->
                simpan(item.id, data)
            }
        },
        onHapus = { item -> konfirmasiHapus(item) }
    )

    companion object {
        private const val SEMUA_PERIODE = "Semua periode"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentPpdbAdminBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiAdmin(this, "Data PPDB", "Calon siswa terdaftar")

        b.rvPpdb.layoutManager = LinearLayoutManager(requireContext())
        b.rvPpdb.adapter = adapter

        b.etCariPpdb.doAfterTextChanged { terapkan() }
        b.actvPeriode.setText(SEMUA_PERIODE, false)
        b.actvPeriode.setOnItemClickListener { _, _, pos, _ ->
            periodeFilter = if (pos == 0) null else periodeOpsi[pos]
            terapkan()
        }

        b.fabTambahSiswa.setOnClickListener {
            DialogFormPpdb.tampilkan(requireContext(), layoutInflater, null) { data ->
                simpan(null, data)
            }
        }

        muat()
    }

    private fun muat() {
        b.progressPpdb.visibility = View.VISIBLE
        AdminApi.request(
            this, Request.Method.GET, "/admin/ppdb", null,
            { json ->
                val arr = json.optJSONArray("data") ?: JSONArray()
                viewLifecycleOwner.lifecycleScope.launch {
                    val list = withContext(Dispatchers.Default) {
                        (0 until arr.length()).map { parsePpdb(arr.getJSONObject(it)) }
                    }
                    semua = list
                    val bb = _b ?: return@launch
                    bb.progressPpdb.visibility = View.GONE

                    periodeOpsi.clear()
                    periodeOpsi.add(SEMUA_PERIODE)
                    periodeOpsi.addAll(
                        list.map { it.periode }.filter { it.isNotBlank() }.distinct().sortedDescending()
                    )
                    bb.actvPeriode.setItems(periodeOpsi.toTypedArray())
                    terapkan()
                }
            },
            {
                _b?.progressPpdb?.visibility = View.GONE
                toast(it)
            }
        )
    }

    private fun parsePpdb(o: JSONObject) = PpdbItem(
        id = o.optString("id"),
        nama = dekripsiAman(o.optString("nama_enc")),
        nik = dekripsiAman(o.optString("nik_enc")),
        nisn = dekripsiAman(o.optString("nisn_enc")),
        noDaftar = o.optString("no_daftar"),
        jk = o.optString("jk"),
        periode = o.optString("periode")
    )

    private fun terapkan() {
        val bb = _b ?: return
        val q = bb.etCariPpdb.text?.toString()?.trim()?.lowercase().orEmpty()
        val hasil = semua.filter { p ->
            (periodeFilter == null || p.periode == periodeFilter) &&
                    (q.isEmpty() ||
                            p.nama.lowercase().contains(q) ||
                            p.nisn.contains(q) ||
                            p.noDaftar.lowercase().contains(q))
        }
        adapter.submitList(hasil)
        bb.tvKosongPpdb.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    /** NISN dan nama dienkripsi di perangkat sebelum dikirim, sama seperti data daftar ulang. */
    private fun simpan(id: String?, data: Map<String, String>) {
        b.progressPpdb.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            val params = withContext(Dispatchers.Default) {
                val nisn = data["nisn"].orEmpty()
                mapOf(
                    "nik_enc" to CryptoAes.encrypt(data["nik"].orEmpty()),
                    "nisn_hash" to CryptoAes.hashPencarian(nisn),
                    "nisn_enc" to CryptoAes.encrypt(nisn),
                    "nama_enc" to CryptoAes.encrypt(data["nama"].orEmpty()),
                    "jenis_kelamin" to data["jenis_kelamin"].orEmpty()
                )
            }
            val method = if (id == null) Request.Method.POST else Request.Method.PUT
            val path = if (id == null) "/admin/ppdb" else "/admin/ppdb/$id"
            AdminApi.request(
                this@FragmentPpdbAdmin, method, path, params,
                {
                    _b?.progressPpdb?.visibility = View.GONE
                    toast("Data tersimpan")
                    muat()
                },
                {
                    _b?.progressPpdb?.visibility = View.GONE
                    toast(it)
                }
            )
        }
    }

    private fun konfirmasiHapus(item: PpdbItem) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus data siswa?")
            .setMessage(item.nama)
            .setPositiveButton("Hapus") { _, _ ->
                b.progressPpdb.visibility = View.VISIBLE
                AdminApi.request(
                    this, Request.Method.DELETE, "/admin/ppdb/${item.id}", null,
                    {
                        toast("Data dihapus")
                        muat()
                    },
                    {
                        _b?.progressPpdb?.visibility = View.GONE
                        toast(it)
                    }
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
