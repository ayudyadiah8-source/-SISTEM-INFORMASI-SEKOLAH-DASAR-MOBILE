package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.toolbox.ImageRequest
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemBeritaBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api

data class BeritaItem(
    val judul: String,
    val kategori: String,
    val tanggal: String,
    val isi: String,
    val foto: String?
)

class BeritaAdapter(
    private val onClick: (BeritaItem) -> Unit
) : ListAdapter<BeritaItem, BeritaAdapter.BeritaViewHolder>(DIFF) {

    class BeritaViewHolder(val binding: ItemBeritaBinding) : RecyclerView.ViewHolder(binding.root) {
        var fotoUrl: String? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BeritaViewHolder {
        val binding = ItemBeritaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BeritaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BeritaViewHolder, position: Int) {
        val item = getItem(position)
        val imageView = holder.binding.ivFotoBerita
        holder.fotoUrl = item.foto
        if (item.foto.isNullOrBlank() || item.foto == "null") {
            imageView.visibility = View.GONE
        } else {
            imageView.visibility = View.VISIBLE
            imageView.setImageResource(R.drawable.ic_photo_library)
            val imageUrl = item.foto
            val request = ImageRequest(
                imageUrl,
                { bitmap -> if (holder.fotoUrl == imageUrl) imageView.setImageBitmap(bitmap) },
                0,
                0,
                ImageView.ScaleType.CENTER_CROP,
                Bitmap.Config.RGB_565,
                { if (holder.fotoUrl == imageUrl) imageView.setImageResource(R.drawable.ic_photo_library) }
            )
            Api.add(imageView.context, request)
        }
        holder.binding.tvKategoriBerita.text = item.kategori
        holder.binding.tvTanggalBerita.text = item.tanggal
        holder.binding.tvJudulBerita.text = item.judul
        val content = item.isi.trim()
        holder.binding.tvIsiBerita.text = if (content.length > 180) {
            "${content.take(180)}..."
        } else {
            content
        }
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<BeritaItem>() {
            override fun areItemsTheSame(oldItem: BeritaItem, newItem: BeritaItem): Boolean =
                oldItem.judul == newItem.judul && oldItem.tanggal == newItem.tanggal

            override fun areContentsTheSame(oldItem: BeritaItem, newItem: BeritaItem): Boolean =
                oldItem == newItem
        }
    }
}
