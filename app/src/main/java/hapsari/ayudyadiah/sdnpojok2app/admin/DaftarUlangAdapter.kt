package hapsari.ayudyadiah.sdnpojok2app.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemDaftarUlangBinding

class DaftarUlangAdapter(
    private val onKlik: (DaftarUlangItem) -> Unit
) : ListAdapter<DaftarUlangItem, DaftarUlangAdapter.VH>(DIFF) {

    class VH(val b: ItemDaftarUlangBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemDaftarUlangBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = getItem(position)
        holder.b.tvInisialNama.text = inisial(d.nama)
        holder.b.tvNamaPendaftarItem.text = d.nama
        holder.b.tvNomorUrutItem.text = "No. ${d.id}"
        holder.b.tvBadgeStatusItem.setBadgeStatus(d.status)
        holder.b.itemRoot.setOnClickListener { onKlik(d) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<DaftarUlangItem>() {
            override fun areItemsTheSame(a: DaftarUlangItem, b: DaftarUlangItem) = a.id == b.id
            override fun areContentsTheSame(a: DaftarUlangItem, b: DaftarUlangItem) = a == b
        }
    }
}