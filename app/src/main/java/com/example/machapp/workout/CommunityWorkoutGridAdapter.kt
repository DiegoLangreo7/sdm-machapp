package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R
import com.example.machapp.util.toHardnessLabel
import com.example.machapp.util.toTypeLabel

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

            val hardness = workout.hardnessLevelCode.toHardnessLabel(itemView.context)
            val type = workout.workoutTypeCode.toTypeLabel(itemView.context)

            tvDetails.text = itemView.context.getString(
                R.string.format_workout_details,
                type,
                hardness,
                "${workout.timeInMinutes.toInt()} min"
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
