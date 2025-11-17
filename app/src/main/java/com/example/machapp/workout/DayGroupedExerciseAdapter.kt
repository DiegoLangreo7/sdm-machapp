package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R

class DayGroupedExerciseAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val data = mutableListOf<DayExerciseItem>()

    fun submit(list: List<DayExerciseItem>) {
        data.clear()
        data.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = data.size

    override fun getItemViewType(position: Int): Int = when (data[position]) {
        is DayExerciseItem.Header -> 0
        is DayExerciseItem.ExerciseRow -> 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        when (viewType) {
            0 -> HeaderVH(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_day_header, parent, false)
            )
            else -> ExerciseVH(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_exercise, parent, false)
            )
        }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = data[position]) {
            is DayExerciseItem.Header -> (holder as HeaderVH).bind(item.day)
            is DayExerciseItem.ExerciseRow -> (holder as ExerciseVH).bind(item.exercise)
        }
    }

    private class HeaderVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvDay: TextView = view.findViewById(R.id.tvDayHeader)
        fun bind(day: String) {
            tvDay.text = day
        }
    }

    private class ExerciseVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTitle: TextView = view.findViewById(R.id.tvExerciseTitle)
        private val tvMeta: TextView = view.findViewById(R.id.tvExerciseMeta)
        private val imgExercise: ImageView = view.findViewById(R.id.imgExercise)
        fun bind(ex: Exercise) {
            tvTitle.text = ex.title
            tvMeta.text = ex.description
            imgExercise.load(ex.imagenUrl) {
                crossfade(true)
                placeholder(R.drawable.baseline_home_24)
                error(R.drawable.baseline_home_24)
            }
        }
    }
}
