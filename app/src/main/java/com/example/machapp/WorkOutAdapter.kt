package com.example.machapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class WorkOutAdapter(
    private val onItemClick: (WorkOut) -> Unit
) : RecyclerView.Adapter<WorkOutAdapter.WorkOutViewHolder>() {

    private val items = mutableListOf<WorkOut>()

    fun submit(list: List<WorkOut>) {
        items.clear()
        items.addAll(list)
        //notifyDataSetChanged()
    }

    inner class WorkOutViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvName: TextView = view.findViewById(R.id.tvOptionName)
        private val imgIcon: ImageView = view.findViewById(R.id.imgIcon)

        init {
            view.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onItemClick(items[pos])
                }
            }
        }

        fun bind(item: WorkOut) {
            tvName.text = item.workOutName
            val resId = itemView.context.resources.getIdentifier(
                item.imagenUrl, "drawable", itemView.context.packageName
            )
            if (resId != 0) {
                imgIcon.setImageResource(resId)
            } else {
                imgIcon.setImageResource(android.R.drawable.ic_menu_help)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkOutViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_work_out, parent, false)
        return WorkOutViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkOutViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}
