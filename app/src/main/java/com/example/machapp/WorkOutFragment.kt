package com.example.machapp

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class WorkOutFragment : Fragment() {

    private lateinit var recyclerVertical: RecyclerView
    private lateinit var groupAdapter: WorkOutGroupAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_work_out, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerVertical = view.findViewById(R.id.recyclerTypeWorkOut)
        recyclerVertical.layoutManager = LinearLayoutManager(requireContext())

        groupAdapter = WorkOutGroupAdapter(
            onItemClick = { item ->
                Toast.makeText(requireContext(), "Seleccionado: ${item.workOutName}", Toast.LENGTH_SHORT).show()
            }
        )
        recyclerVertical.adapter = groupAdapter
        val all = dummyWorkOuts()

        // TÍTULO de cada fila = atributo del workout (aquí usamos workOutType)
        val grouped = groupByUserPolicy(all)

        groupAdapter.submitGroups(grouped)
    }
    private fun groupByUserPolicy(all: List<WorkOut>): Map<String, List<WorkOut>> {
        val (machappList, othersList) = all.partition { it.user.equals("machapp", ignoreCase = true) }

        val machappGrouped = machappList.groupBy { it.workOutType } // varias filas por tipo

        return if (othersList.isEmpty()) {
            machappGrouped
        } else {
            // “Mis rutinas” siempre aparece si hay workouts de usuario != machapp
            machappGrouped + mapOf("Mis rutinas" to othersList)
        }
    }
    // Datos de ejemplo para ver la UI
    private fun dummyWorkOuts(): List<WorkOut> = listOf(
        WorkOut(1, "20 Minute HIIT Workout 01", 25.0, "Novato", "Perder peso", "baseline_home_24","machapp"),
        WorkOut(2, "HIT Express", 20.0, "Novato", "Perder peso", "baseline_home_24","machapp"),
        WorkOut(3, "@HIPERTROFIA 1 SYNERGYM", 40.0, "Novato", "Ganar músculo", "baseline_home_24","machapp"),
        WorkOut(4, "@HIPERTROFIA 2 SYNERGYM", 45.0, "Intermedio", "Ganar músculo", "baseline_home_24","machapp"),
        WorkOut(5, "@ESTIRAMIENTOS 1 SYNERGYM", 12.0, "Principiante", "Bienestar", "baseline_home_24","machapp"),
        WorkOut(6, "@ESTIRAMIENTOS 2 SYNERGYM", 15.0, "Principiante", "Bienestar", "baseline_home_24","machapp"),
        WorkOut(6, "@Manolos Bake 2 SYNERGYM", 15.0, "Principiante", "WorkShop", "baseline_home_24","machapp"),
        WorkOut(6, "@Manolos Bake 2 SYNERGYM", 15.0, "Principiante", "Bienestar", "baseline_home_24","machapp"),
        WorkOut(6, "@Manolos Bake 2 SYNERGYM", 15.0, "Principiante", "Ganar musculo", "baseline_home_24","La Pallaringa")




        )
}
