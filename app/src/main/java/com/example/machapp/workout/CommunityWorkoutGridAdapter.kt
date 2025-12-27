package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R
import com.example.machapp.i18n.I18nMaps

class CommunityWorkoutGridAdapter(
    private val onClickWorkout: (WorkOut) -> Unit
) : RecyclerView.Adapter<CommunityWorkoutGridAdapter.WorkoutGridVH>() {

    private val workouts = mutableListOf<WorkOut>()

    fun submitList(newList: List<WorkOut>) {
        workouts.clear()
        workouts.addAll(newList)
        notifyDataSetChanged()
    }

    inner class WorkoutGridVH(v: View) : RecyclerView.ViewHolder(v) {
        private val tvName: TextView = v.findViewById(R.id.tvWorkoutName)
        private val tvDetails: TextView = v.findViewById(R.id.tvWorkoutDetails)
        private val imgWorkout: ImageView = v.findViewById(R.id.imgWorkout)

        init {
            v.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onClickWorkout(workouts[pos])
            }
        }

        fun bind(workout: WorkOut) {
            tvName.text = workout.workOutName

            val mins = itemView.context.getString(R.string.format_minutes, workout.timeInMinutes.toInt())
            val hardness = I18nMaps.hardnessLabel(itemView.context, workout.hardnessLevelCode)
            val type = I18nMaps.typeLabel(itemView.context, workout.workoutTypeCode)

            tvDetails.text = itemView.context.getString(
                R.string.format_workout_details,
                mins,
                hardness,
                type
            )

            imgWorkout.load(workout.imagenUrl) {
                crossfade(true)
                placeholder(R.drawable.ic_launcher_background)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkoutGridVH =
        WorkoutGridVH(
            LayoutInflater.from(parent.context).inflate(R.layout.item_community_workout_grid, parent, false)
        )

    override fun onBindViewHolder(holder: WorkoutGridVH, position: Int) = holder.bind(workouts[position])

    override fun getItemCount(): Int = workouts.size
}

