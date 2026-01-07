package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R

class SeeAllCommunityAdapter(
    private val onSeeAllClick: () -> Unit
) : RecyclerView.Adapter<SeeAllCommunityAdapter.SeeAllVH>() {

    private var visible: Boolean = false

    companion object {
        const val VIEW_TYPE_SEE_ALL = 1003
    }

    fun setVisible(show: Boolean) {
        if (visible != show) {
            visible = show
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int = if (visible) 1 else 0

    override fun getItemViewType(position: Int): Int = VIEW_TYPE_SEE_ALL

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SeeAllVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_see_all_community, parent, false)
        return SeeAllVH(v, onSeeAllClick)
    }

    override fun onBindViewHolder(holder: SeeAllVH, position: Int) = holder.bind()

    class SeeAllVH(itemView: View, private val onSeeAllClick: () -> Unit) : RecyclerView.ViewHolder(itemView) {
        fun bind() {
            itemView.setOnClickListener { onSeeAllClick() }
        }
    }
}
