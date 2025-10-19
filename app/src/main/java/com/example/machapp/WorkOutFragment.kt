package com.example.machapp

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.snackbar.Snackbar

private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

class WorkOutFragment : Fragment() {

    private var param1: String? = null
    private var param2: String? = null

    private lateinit var recycler: RecyclerView
    private lateinit var fab: ExtendedFloatingActionButton
    private lateinit var adapter: WorkOutAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            param1 = it.getString(ARG_PARAM1)
            param2 = it.getString(ARG_PARAM2)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla el layout del fragment
        return inflater.inflate(R.layout.fragment_work_out, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recycler = view.findViewById(R.id.recyclerTypeWorkOut)
        fab = view.findViewById(R.id.floatingActionButton)

        recycler.layoutManager = GridLayoutManager(requireContext(), 2, GridLayoutManager.HORIZONTAL, false)

        adapter = WorkOutAdapter { item ->
            Toast.makeText(requireContext(), "Seleccionado: ${item.workOutName}", Toast.LENGTH_SHORT).show()
        }

        recycler.adapter = adapter
        adapter.submit(dummyWorkOuts())

        fab.setOnClickListener {
            Snackbar.make(view, "Añadir rutina personalizada", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun dummyWorkOuts(): List<WorkOut> {
        // NOTA: 'imagenUrl' debe coincidir con el nombre de un drawable (p.ej., ic_run)
        // Crea 3-5 ejemplos para ver el carrusel
        return listOf(
            WorkOut(
                id = 1,
                workOutName = "Cardio rápido",
                timeInMinutes = 20.0,
                hardnessLevel = "Media",
                workOutType = "Cardio",
                imagenUrl = "baseline_home_24"
            ),
            WorkOut(
                id = 2,
                workOutName = "Fuerza full body",
                timeInMinutes = 45.0,
                hardnessLevel = "Alta",
                workOutType = "Fuerza",
                imagenUrl = "baseline_home_24"
            ),
            WorkOut(
                id = 3,
                workOutName = "Yoga suave",
                timeInMinutes = 30.0,
                hardnessLevel = "Baja",
                workOutType = "Movilidad",
                imagenUrl = "baseline_home_24"
            ),
            WorkOut(
                id = 4,
                workOutName = "Otra opcion",
                timeInMinutes = 30.0,
                hardnessLevel = "Baja",
                workOutType = "Movilidad",
                imagenUrl = "baseline_home_24"
            )
        )
    }

    companion object {
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            WorkOutFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_PARAM1, param1)
                    putString(ARG_PARAM2, param2)
                }
            }
    }
}