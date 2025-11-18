package com.example.machapp.workout

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R

class WorkOutFragment : Fragment() {

    private lateinit var recyclerVertical: RecyclerView
    private lateinit var groupAdapter: WorkOutGroupAdapter

    // Usamos la Factory simple, el ViewModel ya tiene la lógica dentro
    private val viewModel: WorkOutViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        WorkOutModelFactory(app.database.workOutDao(), app.sessionManager)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_work_out, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerVertical = view.findViewById(R.id.recyclerTypeWorkOut)
        recyclerVertical.layoutManager = LinearLayoutManager(requireContext())

        // Título visible para la sección del usuario (traducido)
        val userSectionTitle = getString(R.string.workout_section_my_workouts)

        groupAdapter = WorkOutGroupAdapter(
            userGroupKey = userSectionTitle, // Pasamos el título final traducido
            onItemClick = { workOut -> openDetails(workOut) },
            onAddClick = {
                findNavController().navigate(R.id.action_workOutFragment_to_addWorkOutFragment)
            }
        )
        recyclerVertical.adapter = groupAdapter

        viewModel.groups.observe(viewLifecycleOwner) { rawMap ->
            // TRADUCIMOS las claves antes de enviarlas al Adapter
            val translatedMap = translateKeys(rawMap)
            groupAdapter.submitGroups(translatedMap)
        }

        viewModel.loadFromDb()
    }

    private fun openDetails(item: WorkOut) {
        val action = WorkOutFragmentDirections.actionWorkOutFragmentToWorkOutDetailsFragment(item)
        findNavController().navigate(action)
    }

    /**
     * Traduce las claves internas (Inglés/Códigos) al idioma del móvil.
     */
    private fun translateKeys(rawMap: Map<String, List<WorkOut>>): Map<String, List<WorkOut>> {
        val newMap = LinkedHashMap<String, List<WorkOut>>()

        // 1. Claves estándar en inglés (Mismo orden que arrays.xml)
        val standardKeys = listOf("Lose weight", "Gain muscle", "Welfare", "Endurance", "Strength")

        // 2. Nombres traducidos del sistema (arrays.xml en el idioma actual)
        val localizedNames = resources.getStringArray(R.array.types_array)

        for ((key, list) in rawMap) {
            val translatedKey = when (key) {
                // Sección Usuario
                WorkOutViewModel.KEY_SECTION_USER -> getString(R.string.workout_section_my_workouts)

                // Sección Comunidad
                WorkOutViewModel.KEY_SECTION_COMMUNITY -> getString(R.string.workout_section_community)

                // Secciones de Tipos
                else -> {
                    // Buscamos si la clave coincide con una de las estándar
                    val index = standardKeys.indexOfFirst { it.equals(key, ignoreCase = true) }

                    if (index != -1 && index < localizedNames.size) {
                        // Si encontramos coincidencia, usamos la traducción del array
                        localizedNames[index]
                    } else {
                        // Si no (ej: "Bienestar"), mostramos el texto tal cual viene
                        key
                    }
                }
            }
            newMap[translatedKey] = list
        }
        return newMap
    }
}