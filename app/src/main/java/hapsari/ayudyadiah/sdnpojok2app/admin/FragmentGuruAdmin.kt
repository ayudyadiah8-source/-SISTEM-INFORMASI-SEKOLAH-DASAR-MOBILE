package hapsari.ayudyadiah.sdnpojok2app.admin

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.android.volley.Request
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentGuruAdminBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.VolleyMultipartRequest
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class FragmentGuruAdmin : Fragment() {
    private var _binding: FragmentGuruAdminBinding? = null
    private val binding get() = _binding!!
    private var semuaGuru: List<GuruAdminItem> = emptyList()
    private var fotoTerpilih: Uri? = null
    private var labelFoto: TextView? = null

    private val adapter = GuruAdminAdapter(
        onEdit = ::formUbah,
        onDelete = ::konfirmasiHapus,
        onPhoto = { url, image -> muatGambar(url, image) }
    )

    private val pilihFoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        fotoTerpilih = uri
        if (uri != null) labelFoto?.text = "Foto baru dipilih"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentGuruAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.topBar.isiAdmin(this, "Data Guru", "Kelola profil guru dan staf")
        binding.rvGuruAdmin.layoutManager = LinearLayoutManager(requireContext())
        binding.rvGuruAdmin.adapter = adapter
        binding.etCariGuruAdmin.doAfterTextChanged { terapkanFilter() }
        binding.fabTambahGuru.setOnClickListener { formTambah() }
        muatGuru()
    }

    private fun muatGuru() {
        binding.progressGuruAdmin.visibility = View.VISIBLE
        AdminApi.request(
            this, Request.Method.GET, "/admin/guru", null,
            onOk = { json ->
                val data = json.optJSONArray("data") ?: JSONArray()
                semuaGuru = (0 until data.length()).map { index -> parseGuru(data.getJSONObject(index)) }
                _binding?.progressGuruAdmin?.visibility = View.GONE
                terapkanFilter()
            },
            onErr = { pesan ->
                _binding?.progressGuruAdmin?.visibility = View.GONE
                toast(pesan)
            }
        )
    }

    private fun parseGuru(json: JSONObject) = GuruAdminItem(
        id = json.optString("id"),
        nama = json.optString("nama"),
        nip = json.optString("nip"),
        bagian = json.optString("bagian"),
        lulusan = json.optString("lulusan"),
        kompetensi = json.optString("kompetensi"),
        foto = json.optString("foto")
            .takeUnless { it == "null" || it.isBlank() }
            ?.let { Api.webUrl(it) }
            .orEmpty()
    )

    private fun terapkanFilter() {
        val query = _binding?.etCariGuruAdmin?.text?.toString()?.trim()?.lowercase().orEmpty()
        val hasil = semuaGuru.filter { guru ->
            query.isEmpty() || guru.nama.lowercase().contains(query) ||
                guru.nip.contains(query) || guru.bagian.lowercase().contains(query)
        }
        adapter.submitList(hasil)
        _binding?.tvKosongGuruAdmin?.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun formTambah() {
        bukaForm(null)
    }

    private fun formUbah(guru: GuruAdminItem) {
        bukaForm(guru)
    }

    private fun bukaForm(guru: GuruAdminItem?) {
        fotoTerpilih = null
        labelFoto = null
        DialogFormGuru.tampilkan(
            requireContext(), layoutInflater, guru,
            onPilihFoto = { button ->
                labelFoto = button
                pilihFoto.launch("image/*")
            },
            onSimpan = { fields -> simpan(guru?.id, fields, fotoTerpilih) }
        )
    }

    private fun simpan(id: String?, fields: Map<String, String>, uri: Uri?) {
        binding.progressGuruAdmin.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            val foto = try {
                uri?.let { imagePart(it) }
            } catch (exception: Exception) {
                _binding?.progressGuruAdmin?.visibility = View.GONE
                toast(exception.message ?: "Foto tidak dapat dibaca")
                return@launch
            }

            val payload = if (id == null) fields else fields + ("_method" to "PUT")
            val path = if (id == null) "/admin/guru" else "/admin/guru/$id"
            AdminApi.multipart(
                this@FragmentGuruAdmin, path, payload, foto,
                onOk = { result ->
                    _binding?.progressGuruAdmin?.visibility = View.GONE
                    toast(result.optString("message", "Data guru tersimpan"))
                    muatGuru()
                },
                onErr = { pesan ->
                    _binding?.progressGuruAdmin?.visibility = View.GONE
                    toast(pesan)
                }
            )
        }
    }

    private suspend fun imagePart(uri: Uri): VolleyMultipartRequest.DataPart = withContext(Dispatchers.IO) {
        val resolver = requireContext().contentResolver
        val mime = resolver.getType(uri)?.lowercase()
        val extension = when (mime) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> throw IllegalArgumentException("Pilih foto JPG, PNG, atau WEBP")
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Foto tidak dapat dibuka")
        require(bytes.size <= 2 * 1024 * 1024) { "Ukuran foto maksimal 2 MB" }
        VolleyMultipartRequest.DataPart("foto.$extension", bytes, mime!!)
    }

    private fun konfirmasiHapus(guru: GuruAdminItem) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus data guru?")
            .setMessage("${guru.nama}\nNIP: ${guru.nip}")
            .setPositiveButton("Hapus") { _, _ ->
                binding.progressGuruAdmin.visibility = View.VISIBLE
                AdminApi.request(
                    this, Request.Method.DELETE, "/admin/guru/${guru.id}", null,
                    onOk = { result ->
                        toast(result.optString("message", "Data guru dihapus"))
                        muatGuru()
                    },
                    onErr = { pesan ->
                        _binding?.progressGuruAdmin?.visibility = View.GONE
                        toast(pesan)
                    }
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _binding = null
        super.onDestroyView()
    }
}
