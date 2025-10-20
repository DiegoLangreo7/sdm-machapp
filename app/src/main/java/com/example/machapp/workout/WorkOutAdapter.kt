package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R

class WorkOutAdapter(
    private val onItemClick: (WorkOut) -> Unit
) : RecyclerView.Adapter<WorkOutAdapter.WorkOutViewHolder>() {

    private val items = mutableListOf<WorkOut>()

    fun submit(list: List<WorkOut>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged() // <— IMPORTANTE
    }

    inner class WorkOutViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvName: TextView = view.findViewById(R.id.tvOptionName)
        private val tvDetail: TextView = view.findViewById(R.id.tvDetails)
        private val imgIcon: ImageView = view.findViewById(R.id.imgIcon)

        init {
            view.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onItemClick(items[pos])
            }
        }

        fun bind(item: WorkOut) {
            tvName.text = item.workOutName
            tvDetail.text = "${item.timeInMinutes.toInt()} min – ${item.hardnessLevel} - ${item.workOutType}"
            imgIcon.load(item.imagenUrl)
            val resId = itemView.context.resources.getIdentifier(
                item.imagenUrl, "drawable", itemView.context.packageName
            )
            imgIcon.setImageResource(if (resId != 0) resId else android.R.drawable.ic_menu_help)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkOutViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_work_out, parent, false)
        return WorkOutViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkOutViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size
}
