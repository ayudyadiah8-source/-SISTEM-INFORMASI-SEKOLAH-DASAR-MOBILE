package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.toolbox.ImageRequest
import hapsari.ayudyadiah.sdnpojok2app.R
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemGuruBinding
import hapsari.ayudyadiah.sdnpojok2app.network.Api
import kotlin.math.roundToInt

data class Guru(
    val nama: String,
    val nip: String,
    val tugas: String,
    val jenjang: String,
    val foto: String? = null
)

class GuruAdapter : ListAdapter<Guru, GuruAdapter.VH>(DIFF) {

    class VH(val b: ItemGuruBinding) : RecyclerView.ViewHolder(b.root) {
        var fotoUrl: String? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemGuruBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val guru = getItem(position)
        val imageView = holder.b.ivFotoGuru
        val photoUrl = guru.foto?.takeIf { it.isNotBlank() && it != "null" }
        holder.fotoUrl = photoUrl
        tampilkanPlaceholder(imageView)

        if (photoUrl != null) {
            imageView.setPadding(0, 0, 0, 0)
            imageView.imageTintList = null
            val imageSize = (52 * imageView.resources.displayMetrics.density).roundToInt()
            val request = ImageRequest(
                photoUrl,
                { bitmap ->
                    if (holder.fotoUrl == photoUrl) {
                        imageView.setImageBitmap(bitmap)
                    }
                },
                imageSize,
                imageSize,
                ImageView.ScaleType.CENTER_CROP,
                Bitmap.Config.RGB_565,
                {
                    if (holder.fotoUrl == photoUrl) {
                        tampilkanPlaceholder(imageView)
                    }
                }
            )
            Api.add(imageView.context, request)
        }

        holder.b.tvNamaGuru.text = guru.nama
        holder.b.tvNipGuru.text = "NIP: ${guru.nip}"
        holder.b.tvTugasGuru.text = guru.tugas
        holder.b.tvJenjangGuru.text = guru.jenjang
    }

    private fun tampilkanPlaceholder(imageView: ImageView) {
        val padding = (12 * imageView.resources.displayMetrics.density).roundToInt()
        imageView.setPadding(padding, padding, padding, padding)
        imageView.imageTintList = ContextCompat.getColorStateList(imageView.context, R.color.sdn_navy)
        imageView.setImageResource(R.drawable.ic_person)
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Guru>() {
            override fun areItemsTheSame(a: Guru, b: Guru) = a.nama == b.nama && a.nip == b.nip
            override fun areContentsTheSame(a: Guru, b: Guru) = a == b
        }
    }
}
