package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R

class ExerciseAdapter : RecyclerView.Adapter<ExerciseAdapter.VH>() {
    private val items = mutableListOf<Exercise>()

    fun submit(list: List<Exercise>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTitle: TextView = view.findViewById(R.id.tvExerciseTitle)
        private val tvMeta: TextView = view.findViewById(R.id.tvExerciseMeta)
        private val img: ImageView = view.findViewById(R.id.imgExercise)
        fun bind(e: Exercise) {
            tvTitle.text = e.title

            // Mostrar información según el tipo de ejercicio
            if (e.exerciseType == "TIME") {
                tvMeta.text = "${e.durationMinutes} min"
            } else {
                val restKeyword = itemView.context.getString(R.string.exercise_keyword_rest)
                tvMeta.text = "${e.sets}x${e.repsPerSet} • $restKeyword ${e.restSeconds}s"
            }

            img.load(e.imagenUrl) {
                crossfade(true)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_exercise, parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size
}
