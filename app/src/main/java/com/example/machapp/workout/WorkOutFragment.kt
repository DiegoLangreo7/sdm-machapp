package com.example.machapp.workout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.util.toTypeLabel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class WorkOutFragment : Fragment() {

    private lateinit var recyclerVertical: RecyclerView
    private lateinit var groupAdapter: WorkOutGroupAdapter

    private val viewModel: WorkOutViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        WorkOutModelFactory(app.sessionManager)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_work_out, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerVertical = view.findViewById(R.id.recyclerTypeWorkOut)
        recyclerVertical.layoutManager = LinearLayoutManager(requireContext())

        val userSectionTitle = getString(R.string.workout_section_my_workouts)
        val communitySectionTitle = getString(R.string.workout_section_community)

        groupAdapter = WorkOutGroupAdapter(
            userGroupKey = userSectionTitle,
            communityGroupKey = communitySectionTitle,
            onItemClick = { workOut -> openDetails(workOut) },
            onAddClick = {
                findNavController().navigate(R.id.action_workOutFragment_to_addWorkOutFragment)
            },
            onSeeAllCommunityClick = {
                findNavController().navigate(R.id.action_workOutFragment_to_communityWorkoutsFragment)
            }
        )
        recyclerVertical.adapter = groupAdapter

        // Observar usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.groups.collect { rawMap ->
                val translatedMap = translateKeys(rawMap)
                groupAdapter.submitGroups(translatedMap)
            }
        }

        view.findViewById<FloatingActionButton>(R.id.fabScanQr).setOnClickListener {
            findNavController().navigate(R.id.action_workOutFragment_to_qrScannerFragment)
        }

        viewModel.loadWorkouts()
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
        val ctx = requireContext()
        val typeCodes = resources.getStringArray(R.array.workout_type_codes)
        for ((key, list) in rawMap) {
            val translatedKey = when (key) {
                // Sección Usuario
                WorkOutViewModel.KEY_SECTION_USER -> getString(R.string.workout_section_my_workouts)

                // Sección Comunidad
                WorkOutViewModel.KEY_SECTION_COMMUNITY -> getString(R.string.workout_section_community)

                // Secciones de Tipos
                else -> {
                    if (typeCodes.contains(key)) key.toTypeLabel(ctx) else key
                }
            }
            newMap[translatedKey] = list
        }
        return newMap
    }
}