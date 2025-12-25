package com.example.machapp.calendar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R
import com.example.machapp.workout.Exercise

class ExerciseChallengeAdapter(
    private val isDone: (Exercise) -> Boolean,
    private val onDoneChanged: (Exercise, Boolean) -> Unit
) : ListAdapter<Exercise, ExerciseChallengeAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<Exercise>() {
        override fun areItemsTheSame(old: Exercise, new: Exercise): Boolean =
            old.id == new.id

        override fun areContentsTheSame(old: Exercise, new: Exercise): Boolean =
            old == new
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_exercise_calendar, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val ivPhoto: ImageView = itemView.findViewById(R.id.ivExercisePhoto)
        private val tvName: TextView = itemView.findViewById(R.id.tvExerciseName)
        private val cbDone: CheckBox = itemView.findViewById(R.id.cbDone)

        fun bind(exercise: Exercise) {
            // Nombre
            tvName.text = exercise.title

            // Imagen (Coil)
            ivPhoto.load(exercise.imagenUrl) {
                crossfade(true)
                placeholder(R.drawable.baseline_home_24)
                error(R.drawable.baseline_home_24)
            }

            // Estado del check (evita rebotes por reciclado)
            cbDone.setOnCheckedChangeListener(null)
            cbDone.isChecked = isDone(exercise)

            cbDone.setOnCheckedChangeListener { _, checked ->
                onDoneChanged(exercise, checked)
            }

            // Tap en item alterna el check
            itemView.setOnClickListener {
                cbDone.isChecked = !cbDone.isChecked
            }
        }
    }
}
