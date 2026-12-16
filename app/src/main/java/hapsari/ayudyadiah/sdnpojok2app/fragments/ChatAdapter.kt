package hapsari.ayudyadiah.sdnpojok2app.fragments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemChatBotBinding
import hapsari.ayudyadiah.sdnpojok2app.databinding.ItemChatUserBinding

data class ChatMsg(val teks: String, val dariUser: Boolean)

class ChatAdapter : androidx.recyclerview.widget.ListAdapter<ChatMsg, RecyclerView.ViewHolder>(DIFF) {

    class UserVH(val b: ItemChatUserBinding) : RecyclerView.ViewHolder(b.root)
    class BotVH(val b: ItemChatBotBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemViewType(position: Int): Int = if (getItem(position).dariUser) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == 1) {
            UserVH(ItemChatUserBinding.inflate(inf, parent, false))
        } else {
            BotVH(ItemChatBotBinding.inflate(inf, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val m = getItem(position)
        when (holder) {
            is UserVH -> holder.b.tvPesanUser.text = m.teks
            is BotVH -> holder.b.tvPesanBot.text = m.teks
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<ChatMsg>() {
            override fun areItemsTheSame(a: ChatMsg, b: ChatMsg) = a === b
            override fun areContentsTheSame(a: ChatMsg, b: ChatMsg) = a == b
        }
    }
}