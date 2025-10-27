package com.example.machapp.workout



import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R
import coil.*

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
        private val imgExercise: ImageView = view.findViewById(R.id.imgExercise)

        fun bind(item: Exercise) {
            tvTitle.text = item.title
            tvMeta.text = item.description
            imgExercise.load(item.imagenUrl) {
                crossfade(true)
                placeholder(R.drawable.baseline_home_24)
                error(R.drawable.baseline_home_24)
                scale(coil.size.Scale.FILL)
                fallback(R.drawable.baseline_home_24)

            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_exercise, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int){
        holder.bind(items[position])
    }
    override fun getItemCount(): Int = items.size
}