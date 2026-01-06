package com.example.machapp.calendar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R
import com.example.machapp.workout.Exercise

class ExerciseChallengeAdapter(
    private val exercises: List<Exercise>,
    private val dateKey: String,
    private val doneMap: Map<String, Boolean>,
    private val onCheckedChanged: (Exercise, Boolean) -> Unit
) : RecyclerView.Adapter<ExerciseChallengeAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvExerciseName)
        val tvDescription: TextView = view.findViewById(R.id.tvExerciseDescription)
        val ivImage: ImageView = view.findViewById(R.id.ivExercisePhoto)
        val cbDone: CheckBox = view.findViewById(R.id.cbDone)
        val cardView: View = view.findViewById(R.id.cardExercise)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_exercise_calendar, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val exercise = exercises[position]
        val key = "${dateKey}_${exercise.id}"

        holder.tvName.text = exercise.title
        holder.tvDescription.text = buildExerciseDescription(exercise)

        holder.ivImage.load(exercise.imagenUrl) {
            crossfade(true)
            placeholder(R.drawable.baseline_home_24)
            error(R.drawable.baseline_home_24)
        }

        holder.cbDone.setOnCheckedChangeListener(null)
        holder.cbDone.isChecked = doneMap[key] == true
        holder.cbDone.setOnCheckedChangeListener { _, checked ->
            onCheckedChanged(exercise, checked)
        }

        holder.cardView.setOnClickListener {
            holder.cbDone.isChecked = !holder.cbDone.isChecked
        }

        holder.cbDone.setOnClickListener {
        }
    }

    override fun getItemCount(): Int = exercises.size

    private fun buildExerciseDescription(exercise: Exercise): String {
        return if (exercise.exerciseType == "TIME") {
            "${exercise.durationMinutes} min"
        } else {
            val seriesPart = "${exercise.sets}x${exercise.repsPerSet}"
            val restPart =
                if (exercise.restSeconds > 0) " · descanso ${exercise.restSeconds} s" else ""
            seriesPart + restPart
        }
    }
}
