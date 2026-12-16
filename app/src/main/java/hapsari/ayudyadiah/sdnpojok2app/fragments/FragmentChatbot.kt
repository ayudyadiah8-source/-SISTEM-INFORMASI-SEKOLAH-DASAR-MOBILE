package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import hapsari.ayudyadiah.sdnpojok2app.databinding.FragmentChatbotBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import hapsari.ayudyadiah.sdnpojok2app.network.isiPublik
import org.json.JSONArray
import org.json.JSONObject

class FragmentChatbot : androidx.fragment.app.Fragment() {

    private var _b: FragmentChatbotBinding? = null
    private val b get() = _b!!

    private val adapter = ChatAdapter()
    private val riwayat = mutableListOf<ChatMsg>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentChatbotBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.topBar.isiPublik(requireContext(), "Asisten Sekolah", "Tanya seputar SDN Pojok 2")

        b.rvChat.layoutManager = LinearLayoutManager(requireContext())
        b.rvChat.adapter = adapter

        tambah(ChatMsg("Halo! Saya asisten SDN Pojok 2. Ada yang bisa saya bantu?", false))

        listOf(b.chipSaran1, b.chipSaran2, b.chipSaran3).forEach { chip ->
            chip.setOnClickListener { kirim(chip.text.toString()) }
        }
        b.btnKirimPesan.setOnClickListener { kirim(b.etPesan.text.toString()) }
    }

    private fun kirim(teks: String) {
        val pesan = teks.trim()
        if (pesan.isEmpty()) return

        val history = JSONArray()
        riwayat.drop(1).takeLast(8).forEach { pesanSebelumnya ->
            history.put(
                JSONObject()
                    .put("role", if (pesanSebelumnya.dariUser) "user" else "assistant")
                    .put("content", pesanSebelumnya.teks)
            )
        }
        val requestBody = JSONObject()
            .put("message", pesan)
            .put("history", history)

        tambah(ChatMsg(pesan, true))
        b.etPesan.setText("")
        setMengetik(true)

        Api.postJson(
            requireContext(),
            Api.url("/chatbot"),
            this,
            requestBody,
            { json ->
                val jawaban = json.optString("message")
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?: "Maaf, saya belum dapat menjawab."
                tambah(ChatMsg(jawaban, false))
                setMengetik(false)
            },
            { pesanError ->
                tambah(ChatMsg(pesanError, false))
                setMengetik(false)
            }
        )
    }

    private fun tambah(pesan: ChatMsg) {
        riwayat.add(pesan)
        adapter.submitList(riwayat.toList())
        _b?.rvChat?.scrollToPosition(riwayat.size - 1)
    }

    private fun setMengetik(aktif: Boolean) {
        _b?.tvMengetik?.visibility = if (aktif) View.VISIBLE else View.GONE
        _b?.btnKirimPesan?.isEnabled = !aktif
    }

    override fun onDestroyView() {
        Api.cancel(this)
        _b = null
        super.onDestroyView()
    }
}
