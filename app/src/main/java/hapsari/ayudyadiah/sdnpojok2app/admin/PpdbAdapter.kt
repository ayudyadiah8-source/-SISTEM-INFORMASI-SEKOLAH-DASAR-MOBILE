package hapsari.ayudyadiah.sdnpojok2app.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemPpdbBinding

class PpdbAdapter(
    private val onEdit: (PpdbItem) -> Unit,
    private val onHapus: (PpdbItem) -> Unit
) : ListAdapter<PpdbItem, PpdbAdapter.VH>(DIFF) {

    class VH(val b: ItemPpdbBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemPpdbBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = getItem(position)
        holder.b.tvInisialPpdb.text = inisial(d.nama)
        holder.b.tvNamaPpdb.text = d.nama
        holder.b.tvNisnPpdb.text = "NISN: ${d.nisn}"
        holder.b.tvPeriodePpdb.text = "${d.periode} • No. ${d.noDaftar}"
        holder.b.btnEditPpdb.setOnClickListener { onEdit(d) }
        holder.b.btnHapusPpdb.setOnClickListener { onHapus(d) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<PpdbItem>() {
            override fun areItemsTheSame(a: PpdbItem, b: PpdbItem) = a.id == b.id
            override fun areContentsTheSame(a: PpdbItem, b: PpdbItem) = a == b
        }
    }
}