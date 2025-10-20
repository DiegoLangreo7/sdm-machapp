package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R

class WorkOutGroupAdapter(
    private val onItemClick: (WorkOut) -> Unit
) : RecyclerView.Adapter<WorkOutGroupAdapter.GroupVH>() {

    // Lista de títulos en orden
    private val titles = mutableListOf<String>()
    // Mapa título -> lista de workouts
    private var groups: Map<String, List<WorkOut>> = emptyMap()
    private val sharedPool = RecyclerView.RecycledViewPool()

    fun submitGroups(newGroups: Map<String, List<WorkOut>>) {
        groups = newGroups
        titles.clear()
        titles.addAll(newGroups.keys)
        notifyDataSetChanged()
    }

    inner class GroupVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTitle: TextView = view.findViewById(R.id.tvTypeName)
        private val rvHorizontal: RecyclerView = view.findViewById(R.id.rvOptions)
        private val innerAdapter = WorkOutAdapter(onItemClick)

        init {
            rvHorizontal.apply {
                layoutManager = LinearLayoutManager(itemView.context, LinearLayoutManager.HORIZONTAL, false)
                adapter = innerAdapter
                setRecycledViewPool(sharedPool)
            }
        }

        fun bind(title: String, items: List<WorkOut>) {
            tvTitle.text = title
            innerAdapter.submit(items)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.recycler_options_work_out, parent, false)
        return GroupVH(v)
    }

    override fun onBindViewHolder(holder: GroupVH, position: Int) {
        val title = titles[position]
        holder.bind(title, groups[title].orEmpty())
    }

    override fun getItemCount(): Int = titles.size
}
