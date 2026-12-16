package hapsari.ayudyadiah.sdnpojok2app.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemAbsensiBinding

data class AbsensiItem(val nama: String, val waktu: String, val status: String)

class AbsensiAdapter : ListAdapter<AbsensiItem, AbsensiAdapter.VH>(DIFF) {

    class VH(val b: ItemAbsensiBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemAbsensiBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = getItem(position)
        holder.b.tvInisialAbsen.text = inisial(d.nama)
        holder.b.tvNamaGuruAbsen.text = d.nama
        holder.b.tvWaktuAbsen.text = d.waktu
        holder.b.tvStatusAbsen.text = d.status
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<AbsensiItem>() {
            override fun areItemsTheSame(a: AbsensiItem, b: AbsensiItem) =
                a.nama == b.nama && a.waktu == b.waktu
            override fun areContentsTheSame(a: AbsensiItem, b: AbsensiItem) = a == b
        }
    }
}