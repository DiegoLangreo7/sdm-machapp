package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R

class WorkOutAdapter(
    private val onClickEntrenamiento: (WorkOut) -> Unit
) : RecyclerView.Adapter<WorkOutAdapter.WorkOutViewHolder>() {

    private val listaEntrenamientos = mutableListOf<WorkOut>()

    fun submit(nuevosEntrenamientos: List<WorkOut>) {
        listaEntrenamientos.clear()
        listaEntrenamientos.addAll(nuevosEntrenamientos)
        notifyDataSetChanged()
    }

    inner class WorkOutViewHolder(vistaItem: View) : RecyclerView.ViewHolder(vistaItem) {
        private val tvNombreEntrenamiento: TextView = vistaItem.findViewById(R.id.tvOptionName)
        private val tvDetalleEntrenamiento: TextView = vistaItem.findViewById(R.id.tvDetails)
        private val imgPortadaEntrenamiento: ImageView = vistaItem.findViewById(R.id.imgIcon)

        init {
            vistaItem.setOnClickListener {
                val posicion = bindingAdapterPosition
                if (posicion != RecyclerView.NO_POSITION) {
                    onClickEntrenamiento(listaEntrenamientos[posicion])
                }
            }
        }

        fun bind(entrenamiento: WorkOut) {
            tvNombreEntrenamiento.text = entrenamiento.workOutName

            val mins = itemView.context.getString(R.string.format_minutes, entrenamiento.timeInMinutes.toInt())

            // Nota: hardnessLevel y workOutType vienen de la DB. Si se guardaron traducidos,
            // se mostrarán en ese idioma. Lo ideal es guardar IDs, pero eso requiere cambiar la DB.
            val details = itemView.context.getString(
                R.string.format_workout_details,
                mins,
                entrenamiento.hardnessLevel,
                entrenamiento.workOutType
            )

            tvDetalleEntrenamiento.text = details

            imgPortadaEntrenamiento.load(entrenamiento.imagenUrl)
            val imagenResId = itemView.context.resources.getIdentifier(
                entrenamiento.imagenUrl,
                "drawable",
                itemView.context.packageName
            )
            imgPortadaEntrenamiento.setImageResource(
                if (imagenResId != 0) imagenResId else android.R.drawable.ic_menu_help
            )
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkOutViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_work_out, parent, false)
        return WorkOutViewHolder(vista)
    }

    override fun onBindViewHolder(holder: WorkOutViewHolder, position: Int) {
        holder.bind(listaEntrenamientos[position])
    }

    override fun getItemCount(): Int = listaEntrenamientos.size
}