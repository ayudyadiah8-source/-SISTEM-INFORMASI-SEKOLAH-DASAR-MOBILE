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
import hapsari.ayudyadiah.sdnpojok2app.Constants
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentDaftarUlangAdminBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.toast
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray

class FragmentDaftarUlangAdmin : Fragment() {

    private var _b: FragmentDaftarUlangAdminBinding? = null
    private val b get() = _b!!

    private val adapter = DaftarUlangAdapter { item ->
        hostActivity().openFragment(FragmentDetailVerifikasi.newInstance(item.id), addToBackStack = true)
    }

    private var semua: List<DaftarUlangItem> = emptyList()
    private var filterStatus: String? = null
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentDaftarUlangAdminBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiAdmin(this, "Verifikasi", "Daftar ulang siswa")

        b.rvDaftarUlang.layoutManager = LinearLayoutManager(requireContext())
        b.rvDaftarUlang.adapter = adapter

        b.etCariDu.doAfterTextChanged { terapkan() }

        b.chipGroupStatus.setOnCheckedStateChangeListener { _, ids ->
            filterStatus = when (ids.firstOrNull()) {
                R.id.chipMenunggu -> Constants.STATUS_MENUNGGU
                R.id.chipDiterima -> Constants.STATUS_DITERIMA
                R.id.chipDitolak -> Constants.STATUS_DITOLAK
                R.id.chipBelum -> Constants.STATUS_BELUM
                else -> null
            }
            terapkan()
        }

        b.swipeRefresh.setOnRefreshListener { muat() }

        muat()
    }

    private fun muat() {
        _b?.swipeRefresh?.isRefreshing = true
        AdminApi.request(
            this, Request.Method.GET, "/admin/daftar-ulang", null,
            { json ->
                val data: JSONArray = json.optJSONArray("data") ?: JSONArray()
                viewLifecycleOwner.lifecycleScope.launch {
                    semua = withContext(Dispatchers.Default) {
                        (0 until data.length()).mapNotNull { data.optJSONObject(it)?.toDaftarUlangItem() }
                    }
                    _b?.swipeRefresh?.isRefreshing = false
                    terapkan()
                }
            },
            {
                _b?.swipeRefresh?.isRefreshing = false
                toast(it)
            }
        )
    }

    private fun terapkan() {
        val bb = _b ?: return
        val q = bb.etCariDu.text?.toString()?.trim()?.lowercase().orEmpty()
        val hasil = semua.filter { d ->
            (filterStatus == null || d.status == filterStatus) &&
                    (q.isEmpty() || d.nama.lowercase().contains(q) || d.nisn.contains(q))
        }
        adapter.submitList(hasil)
        bb.tvKosongDu.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
