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

class WorkOutAdapter(
    private val onClickEntrenamiento: (WorkOut) -> Unit
) : RecyclerView.Adapter<WorkOutAdapter.WorkOutViewHolder>() {

    private val lista = mutableListOf<WorkOut>()

    companion object {
        const val VIEW_TYPE_WORKOUT = 1001
    }

    fun submit(nuevos: List<WorkOut>) {
        lista.clear()
        lista.addAll(nuevos)
        notifyDataSetChanged()
    }

    inner class WorkOutViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        private val tvNombre: TextView = v.findViewById(R.id.tvOptionName)
        private val tvDetalle: TextView = v.findViewById(R.id.tvDetails)
        private val imgPortada: ImageView = v.findViewById(R.id.imgIcon)

        init {
            v.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onClickEntrenamiento(lista[pos])
            }

            // Ajustar el ancho dinámicamente para mostrar aproximadamente el 85% de la pantalla
            // dejando visible un 15% de la siguiente tarjeta
            v.post {
                val displayMetrics = v.context.resources.displayMetrics
                val screenWidth = displayMetrics.widthPixels
                // Calculamos el ancho como 85% del ancho de pantalla
                val cardWidth = (screenWidth * 0.85).toInt()
                val layoutParams = v.layoutParams
                layoutParams.width = cardWidth
                v.layoutParams = layoutParams
            }
        }

        fun bind(w: WorkOut) {
            tvNombre.text = w.workOutName
            val hardness = w.hardnessLevelCode.toHardnessLabel(itemView.context)
            val type = w.workoutTypeCode.toTypeLabel(itemView.context)
            tvDetalle.text = itemView.context.getString(
                R.string.format_workout_details,
                type,
                hardness,
                "${w.timeInMinutes.toInt()} min"
            )
            imgPortada.load(w.imagenUrl) {
                crossfade(true)
            }
        }
    }

    override fun getItemViewType(position: Int): Int = VIEW_TYPE_WORKOUT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkOutViewHolder =
        WorkOutViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_work_out, parent, false)
        )

    override fun onBindViewHolder(holder: WorkOutViewHolder, position: Int) = holder.bind(lista[position])
    override fun getItemCount(): Int = lista.size
}
