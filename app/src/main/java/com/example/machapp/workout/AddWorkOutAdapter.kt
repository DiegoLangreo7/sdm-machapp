package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R

class AddWorkoutAdapter(
    private val onAddClick: () -> Unit
) : RecyclerView.Adapter<AddWorkoutAdapter.AddVH>() {

    private var visible: Boolean = false

    companion object {
        const val VIEW_TYPE_ADD = 1002
    }

    fun setVisible(show: Boolean) {
        if (visible != show) {
            visible = show
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int = if (visible) 1 else 0

    override fun getItemViewType(position: Int): Int = VIEW_TYPE_ADD

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AddVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_add_workout, parent, false)
        return AddVH(v, onAddClick)
    }

    override fun onBindViewHolder(holder: AddVH, position: Int) = holder.bind()

    class AddVH(itemView: View, private val onAddClick: () -> Unit) : RecyclerView.ViewHolder(itemView) {
        fun bind() {
            itemView.setOnClickListener { onAddClick() }
        }
    }
}
