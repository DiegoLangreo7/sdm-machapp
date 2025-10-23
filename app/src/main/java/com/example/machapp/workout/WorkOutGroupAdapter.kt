package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R

/**
 * Adapter vertical de grupos de entrenamientos.
 *
 * - Siempre coloca el grupo del usuario (clave [userGroupKey]) en primera posición.
 * - En el carrusel del usuario añade al final una tarjeta "Crear entrenamiento personalizado"
 *   mediante un [ConcatAdapter].
 *
 * No modifica el contenido de cada grupo; solo reordena poniendo el del usuario primero.
 */
class WorkOutGroupAdapter(
    private val userGroupKey: String,                 // Clave que identifica el grupo del usuario (p. ej. "Tus rutinas")
    private val onItemClick: (WorkOut) -> Unit,       // Callback al pulsar un entrenamiento
    private val onAddClick: () -> Unit                // Callback al pulsar la tarjeta de "añadir"
) : RecyclerView.Adapter<WorkOutGroupAdapter.GroupVH>() {

    // Lista ordenada de títulos de grupo que pinta el RecyclerView vertical.
    private val listaTitulosGrupo = mutableListOf<String>()

    // Mapa "título de grupo" -> "entrenamientos del grupo".
    private var mapaGrupos: Map<String, List<WorkOut>> = emptyMap()

    // Pool compartido para reciclar ViewHolders de los carruseles horizontales.
    private val poolReciclajeCompartido = RecyclerView.RecycledViewPool()

    /**
     * Recibe los grupos y los reordena para que el del usuario vaya primero.
     * Si no existe el grupo del usuario, se crea vacío para que aparezca su carrusel
     * con la tarjeta de "añadir".
     */
    fun submitGroups(newGroups: Map<String, List<WorkOut>>) {
        val gruposOrdenados = LinkedHashMap<String, List<WorkOut>>()

        // 1) Inserta primero el grupo del usuario (vacío si no existe).
        if (newGroups.containsKey(userGroupKey)) {
            gruposOrdenados[userGroupKey] = newGroups[userGroupKey].orEmpty()
        } else {
            gruposOrdenados[userGroupKey] = emptyList()
        }

        // 2) Añade el resto de grupos manteniendo su orden de entrada.
        for ((clave, lista) in newGroups) if (clave != userGroupKey) gruposOrdenados[clave] = lista

        // Actualiza fuente de datos y notifica.
        mapaGrupos = gruposOrdenados
        listaTitulosGrupo.clear()
        listaTitulosGrupo.addAll(gruposOrdenados.keys)
        notifyDataSetChanged()
    }

    /**
     * ViewHolder de una sección (título + carrusel horizontal).
     */
    inner class GroupVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTituloGrupo: TextView = view.findViewById(R.id.tvTypeName)
        private val rvCarrusel: RecyclerView = view.findViewById(R.id.rvOptions)

        // Adapter con los entrenamientos del carrusel.
        private val adapterWorkOut = WorkOutAdapter(onItemClick)

        // Adapter de la tarjeta "Crear entrenamiento personalizado".
        private val adapterAnadir = AddWorkoutAdapter(onAddClick)

        // Se concatenan: primero entrenamientos, luego tarjeta de "añadir".
        private val adapterCombinado = ConcatAdapter(adapterWorkOut, adapterAnadir)

        init {
            // Configura el carrusel horizontal.
            rvCarrusel.apply {
                layoutManager = LinearLayoutManager(itemView.context, LinearLayoutManager.HORIZONTAL, false)
                adapter = adapterCombinado
                setRecycledViewPool(poolReciclajeCompartido)
                setHasFixedSize(true)
                itemAnimator = DefaultItemAnimator()
            }
        }

        /**
         * Vincula el título y la lista de entrenamientos del grupo.
         * La tarjeta de "añadir" solo es visible en el grupo del usuario.
         */
        fun bind(tituloGrupo: String, entrenamientos: List<WorkOut>) {
            tvTituloGrupo.text = tituloGrupo
            adapterWorkOut.submit(entrenamientos)

            val esGrupoUsuario = tituloGrupo == userGroupKey
            adapterAnadir.setVisible(esGrupoUsuario)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupVH {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.recycler_options_work_out, parent, false)
        return GroupVH(vista)
    }

    override fun onBindViewHolder(holder: GroupVH, position: Int) {
        val titulo = listaTitulosGrupo[position]
        holder.bind(titulo, mapaGrupos[titulo].orEmpty())
    }

    override fun getItemCount(): Int = listaTitulosGrupo.size
}