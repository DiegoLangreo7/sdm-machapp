package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R

/**
 * Adapter para mostrar una lista horizontal de entrenamientos.
 *
 * Recibe un [onClickEntrenamiento] que se invoca cuando el usuario pulsa un elemento.
 */
class WorkOutAdapter(
    private val onClickEntrenamiento: (WorkOut) -> Unit
) : RecyclerView.Adapter<WorkOutAdapter.WorkOutViewHolder>() {

    private val listaEntrenamientos = mutableListOf<WorkOut>()

    /**
     * Reemplaza el contenido mostrado con [nuevosEntrenamientos].
     * Se usa notifyDataSetChanged() por simplicidad dado que la lista es corta
     * o los cambios no están difundidos por DiffUtil.
     */
    fun submit(nuevosEntrenamientos: List<WorkOut>) {
        listaEntrenamientos.clear()
        listaEntrenamientos.addAll(nuevosEntrenamientos)
        notifyDataSetChanged() // <— IMPORTANTE: fuerza el rebind de todos los items
    }

    /**
     * ViewHolder responsable de enlazar los datos de un [WorkOut] con la vista.
     */
    inner class WorkOutViewHolder(vistaItem: View) : RecyclerView.ViewHolder(vistaItem) {
        private val tvNombreEntrenamiento: TextView = vistaItem.findViewById(R.id.tvOptionName)
        private val tvDetalleEntrenamiento: TextView = vistaItem.findViewById(R.id.tvDetails)
        private val imgPortadaEntrenamiento: ImageView = vistaItem.findViewById(R.id.imgIcon)

        init {
            // Maneja el click sobre el ítem y envía el WorkOut correspondiente.
            vistaItem.setOnClickListener {
                val posicion = bindingAdapterPosition
                if (posicion != RecyclerView.NO_POSITION) {
                    onClickEntrenamiento(listaEntrenamientos[posicion])
                }
            }
        }

        /**
         * Pinta los datos de [entrenamiento] en la UI del ítem.
         */
        fun bind(entrenamiento: WorkOut) {
            // Nombre principal del entrenamiento.
            tvNombreEntrenamiento.text = entrenamiento.workOutName

            // Detalle: minutos, dificultad y tipo.
            tvDetalleEntrenamiento.text =
                "${entrenamiento.timeInMinutes.toInt()} min – ${entrenamiento.hardnessLevel} - ${entrenamiento.workOutType}"

            // Carga de imagen:
            // 1) Se intenta con Coil (útil si 'imagenUrl' fuera una URL remota).
            imgPortadaEntrenamiento.load(entrenamiento.imagenUrl)

            // 2) Si 'imagenUrl' apunta a un recurso drawable local por nombre,
            //    se resuelve y se aplica; en caso contrario, se muestra un icono por defecto.
            //    Nota: esta línea sobrescribe lo cargado por Coil si existe drawable local.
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