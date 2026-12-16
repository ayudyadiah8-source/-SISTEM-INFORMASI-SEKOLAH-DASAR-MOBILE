package hapsari.ayudyadiah.sdnpojok2app.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemGuruAdminBinding

class GuruAdminAdapter(
    private val onEdit: (GuruAdminItem) -> Unit,
    private val onDelete: (GuruAdminItem) -> Unit,
    private val onPhoto: (String, ImageView) -> Unit
) : ListAdapter<GuruAdminItem, GuruAdminAdapter.VH>(DIFF) {

    class VH(val binding: ItemGuruAdminBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemGuruAdminBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.binding.tvNamaGuruAdmin.text = item.nama
        holder.binding.tvNipGuruAdmin.text = "NIP: ${item.nip.ifBlank { "-" }}"
        holder.binding.tvBagianGuruAdmin.text = item.bagian
        val photoView = holder.binding.ivFotoGuruAdmin
        photoView.setImageResource(R.drawable.ic_person)
        photoView.tag = null
        if (item.foto.isBlank()) {
            val padding = (12 * photoView.resources.displayMetrics.density).toInt()
            photoView.setPadding(padding, padding, padding, padding)
            photoView.imageTintList = ContextCompat.getColorStateList(photoView.context, R.color.sdn_navy)
        } else {
            photoView.setPadding(0, 0, 0, 0)
            photoView.imageTintList = null
        }
        onPhoto(item.foto, photoView)
        holder.binding.btnEditGuruAdmin.setOnClickListener { onEdit(item) }
        holder.binding.btnHapusGuruAdmin.setOnClickListener { onDelete(item) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<GuruAdminItem>() {
            override fun areItemsTheSame(oldItem: GuruAdminItem, newItem: GuruAdminItem): Boolean = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: GuruAdminItem, newItem: GuruAdminItem): Boolean = oldItem == newItem
        }
    }
}
