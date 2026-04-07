package com.nexus.assistant.ui

import android.view.*
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.nexus.assistant.R
import java.text.SimpleDateFormat
import java.util.*

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val isAction: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

class ChatAdapter(private val list: MutableList<ChatMessage>) :
    RecyclerView.Adapter<ChatAdapter.VH>() {

    var onLongClick: ((ChatMessage) -> Unit)? = null

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvMsg: TextView = v.findViewById(R.id.tvMessage)
        val tvTime: TextView = v.findViewById(R.id.tvTime)
    }

    override fun getItemViewType(pos: Int) = when {
        list[pos].isUser -> 1
        list[pos].isAction -> 2
        else -> 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, type: Int): VH {
        val layout = when (type) {
            1 -> R.layout.item_user_message
            2 -> R.layout.item_action_message
            else -> R.layout.item_nexus_message
        }
        return VH(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val msg = list[pos]
        h.tvMsg.text = msg.text
        h.tvTime.text = SimpleDateFormat("hh:mm a", Locale.getDefault())
            .format(Date(msg.timestamp))
        h.itemView.setOnLongClickListener { onLongClick?.invoke(msg); true }
    }

    override fun getItemCount() = list.size
}
