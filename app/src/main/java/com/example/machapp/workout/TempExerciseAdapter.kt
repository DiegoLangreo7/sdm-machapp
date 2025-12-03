package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load // IMPORTANTE: Necesario para cargar la imagen
import com.example.machapp.R

data class TempExerciseItem(
    val name: String,
    val sets: Int,
    val repsPerSet: Int,
    val restSeconds: Int,
    val photoUri: String?,
    val dayCode: String
)

class TempExerciseAdapter(
    private val items: MutableList<TempExerciseItem>,
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<TempExerciseAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val iv: ImageView = view.findViewById(R.id.ivPhoto)
        private val tvName: TextView = view.findViewById(R.id.tvName)
        private val tvReps: TextView = view.findViewById(R.id.tvReps)
        private val tvRest: TextView = view.findViewById(R.id.tvRest)
        private val btnRemove: Button = view.findViewById(R.id.btnRemove)

        fun bind(item: TempExerciseItem) {
            tvName.text = item.name

            tvReps.text = "${item.sets}x${item.repsPerSet}"

            tvRest.text = "${item.restSeconds}s"

            if (!item.photoUri.isNullOrEmpty()) {
                iv.load(item.photoUri) {
                    crossfade(true)
                }
            } else {
                // Si no hay URL, ponemos un icono por defecto
                iv.load(android.R.drawable.ic_menu_gallery)
            }

            btnRemove.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onRemove(pos)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_temp_exercise, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size
}