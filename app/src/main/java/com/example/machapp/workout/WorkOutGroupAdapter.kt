package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.R

class WorkOutGroupAdapter(
    private val userGroupKey: String, // Recibimos "Mis rutinas" o "My Workouts"
    private val communityGroupKey: String, // Recibimos "Rutinas de la comunidad" o "Community Workouts"
    private val onItemClick: (WorkOut) -> Unit,
    private val onAddClick: () -> Unit,
    private val onSeeAllCommunityClick: () -> Unit
) : RecyclerView.Adapter<WorkOutGroupAdapter.GroupVH>() {

    private val listaTitulosGrupo = mutableListOf<String>()
    private var mapaGrupos: Map<String, List<WorkOut>> = emptyMap()

    fun submitGroups(newGroups: Map<String, List<WorkOut>>) {
        val gruposOrdenados = LinkedHashMap<String, List<WorkOut>>()

        // 1. Forzamos que el grupo del usuario vaya primero
        if (newGroups.containsKey(userGroupKey)) {
            gruposOrdenados[userGroupKey] = newGroups[userGroupKey].orEmpty()
        } else {
            gruposOrdenados[userGroupKey] = emptyList()
        }

        // 2. Añadimos el resto tal cual vienen (ya vienen ordenados del ViewModel/Translate)
        for ((clave, lista) in newGroups) {
            if (clave != userGroupKey) {
                gruposOrdenados[clave] = lista
            }
        }

        mapaGrupos = gruposOrdenados
        listaTitulosGrupo.clear()
        listaTitulosGrupo.addAll(gruposOrdenados.keys)
        notifyDataSetChanged()
    }

    inner class GroupVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTituloGrupo: TextView = view.findViewById(R.id.tvTypeName)
        private val ivSectionIcon: ImageView = view.findViewById(R.id.ivSectionIcon)
        private val rvCarrusel: RecyclerView = view.findViewById(R.id.rvOptions)
        private val adapterWorkOut = WorkOutAdapter(onItemClick)
        private val adapterAnadir = AddWorkoutAdapter(onAddClick)
        private val adapterSeeAll = SeeAllCommunityAdapter(onSeeAllCommunityClick)

        // Configurar ConcatAdapter con isolateViewTypes = true
        private val config = ConcatAdapter.Config.Builder()
            .setIsolateViewTypes(true)
            .build()
        private val adapterCombinado = ConcatAdapter(config, adapterWorkOut, adapterAnadir, adapterSeeAll)

        init {
            rvCarrusel.apply {
                layoutManager = LinearLayoutManager(itemView.context, LinearLayoutManager.HORIZONTAL, false)
                adapter = adapterCombinado
                // REMOVIDO: setRecycledViewPool - esto causaba el conflicto
                setHasFixedSize(true)
                itemAnimator = DefaultItemAnimator()
            }
        }

        fun bind(tituloGrupo: String, entrenamientos: List<WorkOut>) {
            tvTituloGrupo.text = tituloGrupo

            val iconRes = when {
                tituloGrupo == userGroupKey -> R.drawable.baseline_folder_24
                tituloGrupo == communityGroupKey -> R.drawable.baseline_people_24
                else -> getSectionIcon(tituloGrupo)
            }
            ivSectionIcon.setImageResource(iconRes)

            adapterWorkOut.submit(entrenamientos)
            // Solo mostramos el botón "Añadir" en la sección del usuario
            adapterAnadir.setVisible(tituloGrupo == userGroupKey)
            // Solo mostramos el botón "Ver más" en la sección de comunidad
            adapterSeeAll.setVisible(tituloGrupo == communityGroupKey)
        }

        private fun getSectionIcon(titulo: String): Int {
            // Mapeo de iconos por categoría usando palabras clave
            return when {
                titulo.contains("peso", ignoreCase = true) ||
                        titulo.contains("weight", ignoreCase = true) -> R.drawable.baseline_trending_down_24

                titulo.contains("músculo", ignoreCase = true) ||
                        titulo.contains("muscle", ignoreCase = true) -> R.drawable.ic_dumbbell

                titulo.contains("bienestar", ignoreCase = true) ||
                        titulo.contains("welfare", ignoreCase = true) -> R.drawable.baseline_spa_24

                titulo.contains("resistencia", ignoreCase = true) ||
                        titulo.contains("endurance", ignoreCase = true) -> R.drawable.baseline_directions_run_24

                titulo.contains("fuerza", ignoreCase = true) ||
                        titulo.contains("strength", ignoreCase = true) -> R.drawable.baseline_fitness_center_24

                else -> R.drawable.baseline_category_24
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupVH {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.recycler_options_work_out, parent, false)
        return GroupVH(vista)
    }

    override fun onBindViewHolder(holder: GroupVH, position: Int) {
        val titulo = listaTitulosGrupo[position]
        holder.bind(titulo, mapaGrupos[titulo].orEmpty())
    }

    override fun getItemCount(): Int = listaTitulosGrupo.size
}