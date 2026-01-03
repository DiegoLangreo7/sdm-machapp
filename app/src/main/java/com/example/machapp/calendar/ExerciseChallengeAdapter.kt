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
        private val tvDescription: TextView = itemView.findViewById(R.id.tvExerciseDescription)
        private val cbDone: CheckBox = itemView.findViewById(R.id.cbDone)

        fun bind(exercise: Exercise) {
            tvName.text = exercise.title
            tvDescription.text = buildExerciseDescription(exercise)

            ivPhoto.load(exercise.imagenUrl) {
                crossfade(true)
                placeholder(R.drawable.baseline_home_24)
                error(R.drawable.baseline_home_24)
            }

            cbDone.setOnCheckedChangeListener(null)
            cbDone.isChecked = isDone(exercise)

            cbDone.setOnCheckedChangeListener { _, checked ->
                onDoneChanged(exercise, checked)
            }

            itemView.setOnClickListener {
                cbDone.isChecked = !cbDone.isChecked
            }
        }
    }

    private fun buildExerciseDescription(exercise: Exercise): String {
        val seriesPart = "${exercise.sets}x${exercise.repsPerSet}"
        val restPart = if (exercise.restSeconds > 0) " · descanso ${exercise.restSeconds} s" else ""
        return seriesPart + restPart
    }
}
